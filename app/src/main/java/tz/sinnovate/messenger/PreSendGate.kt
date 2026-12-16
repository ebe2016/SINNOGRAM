/*
 * File: PreSendGate.kt
 * Purpose: AI-09 pre-send quality gate (A086): every AI auto-reply is checked BEFORE it goes to the customer,
 *          so mistakes like an invented course name, agenda, fee or date are stopped instead of only being
 *          reported an hour later by Reply review.
 * What it does:
 *   - Modes (Settings → AI jobs → "Check replies before sending"): Off, Basic (fixed checks only), Smart (default:
 *     fixed checks + independent AI review), Strict (Smart, and a "minor" finding also needs a fix), Human approval
 *     (every reply is held for you).
 *   - A087 (AI-11.05): fixed check "answer-first" – a reply that is only a menu when the customer asked a question.
 *   - Fixed checks: every TSh amount in the reply must be a fee in the live svt.ac.tz course records (price,
 *     discount or non-Tanzanian price); every "Course N" must exist; no class / Zoom link is ever handed out.
 *   - Independent review: the same reviewer as Reply review (Claude, same instructions and live knowledge the
 *     replier had, same strict JSON) judges the draft before sending: ok / minor / material + corrected reply.
 *     Decisions: APPROVE (send as written), REVISE (send the reviewer's corrected reply after it passes a second
 *     review; at most 2 rounds), BLOCK / ESCALATE (hold: not sent).
 *   - Fail-closed: when the reviewer cannot be reached or answers badly in Smart/Strict, the reply is HELD for
 *     you rather than sent unchecked. Held replies go on the Officer list with the draft, the reason and the
 *     corrected text, and ring the mistake alert.
 *   - The pure rules (amount extraction, decision table) are mirrored in tools/test_presend_a086.py.
 * Created: 2026-12-16 (A086)
 */
package tz.sinnovate.messenger

import org.json.JSONArray

object PreSendGate {

    const val OFF = 0
    const val BASIC = 1
    const val SMART = 2
    const val STRICT = 3
    const val HUMAN = 4
    const val MAX_ROUNDS = 2

    val MODES = listOf(OFF to "Off", BASIC to "Basic – fixed checks only", SMART to "Smart – fixed checks + AI review (recommended)",
        STRICT to "Strict – also fix minor issues", HUMAN to "Human approval – hold every reply for me")

    data class Decision(val action: String, val text: String, val why: String, val category: String = "",
                        val corrected: String = "", val rounds: Int = 0)

    // ---------------- fixed checks ----------------

    // [P001] Amounts written as "TSh 550,000", "Tsh 550000", "550,000/=", "TZS 550,000" (shillings)
    fun amounts(text: String): List<Long> {
        val out = mutableListOf<Long>()
        Regex("(?i)(?:tsh\\.?|tzs|shs?\\.?)\\s*([0-9][0-9,.\\s]{2,12}[0-9])").findAll(text).forEach { m ->
            m.groupValues[1].replace(Regex("[,.\\s]"), "").toLongOrNull()?.let { out.add(it) }
        }
        Regex("([0-9][0-9,]{2,12})\\s*/=").findAll(text).forEach { m ->
            m.groupValues[1].replace(",", "").toLongOrNull()?.let { out.add(it) }
        }
        return out.distinct()
    }

    // [P002] Every valid fee in shillings from the live course records (price, discount, non-Tanzanian price)
    fun knownFees(coursesJson: String): Set<Long> = try {
        val arr = JSONArray(coursesJson.ifBlank { "[]" })
        val s = HashSet<Long>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            for (k in listOf("price_cents", "discount_price_cents", "non_tz_price_cents")) {
                if (!o.isNull(k)) o.optLong(k).takeIf { it > 0 }?.let { s.add(it / 100) }
            }
        }
        s
    } catch (_: Exception) { emptySet() }

    fun courseNumbers(coursesJson: String): Set<Int> = try {
        val arr = JSONArray(coursesJson.ifBlank { "[]" })
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optInt("course_number", -1)?.takeIf { n -> n > 0 } }.toSet()
    } catch (_: Exception) { emptySet() }

    // [P003] Fixed checks; returns the problems found (empty = passed)
    fun fixedChecks(reply: String, fees: Set<Long>, numbers: Set<Int>): List<String> {
        val p = mutableListOf<String>()
        if (fees.isNotEmpty()) {
            amounts(reply).filter { it >= 1000 && it !in fees }.forEach {
                p.add("fee: TSh " + String.format(java.util.Locale.US, "%,d", it) + " is not a fee in the live course records")
            }
        }
        if (numbers.isNotEmpty()) {
            Regex("(?i)\\b(?:course|kozi)\\s*(?:namba|no\\.?|number|#)?\\s*(\\d{1,2})\\b").findAll(reply).forEach { m ->
                val n = m.groupValues[1].toInt()
                if (n !in numbers) p.add("name: Course $n does not exist")
            }
        }
        if (Regex("(?i)zoom\\.us/|meet\\.google\\.com/").containsMatchIn(reply)) p.add("link: a class link must never be sent by the AI")
        return p
    }

    // [P003b] A087 (AI-11.05): the fixed checks plus the answer-first check (a menu instead of an answer)
    fun allFixed(reply: String, customer: String, fees: Set<Long>, numbers: Set<Int>): List<String> =
        fixedChecks(reply, fees, numbers) + listOfNotNull(AnswerFirst.check(customer, reply))

    // ---------------- decision table ----------------

    // [P004] What to do with one review verdict in a mode. "send" / "revise" / "hold"
    fun decide(mode: Int, verdict: String, hasCorrected: Boolean, round: Int): String = when {
        verdict == "ok" -> "send"
        verdict == "minor" && mode != STRICT -> "send"
        hasCorrected && round < MAX_ROUNDS -> "revise"
        else -> "hold"
    }

    // ---------------- the gate (background thread) ----------------

    // [P005] Check one draft. Never throws. In Smart/Strict a failure of the reviewer HOLDS the reply (fail-closed).
    fun check(prefs: Prefs, system: String, customer: String, context: String, draft: String,
              chat: String, provider: String): Decision {
        val mode = prefs.psMode
        if (mode == OFF) return Decision("send", draft, "pre-send check off")
        if (mode == HUMAN) return Decision("hold", draft, "Human approval: every reply waits for you")
        val fees = knownFees(prefs.knowCoursesJson)
        val nums = courseNumbers(prefs.knowCoursesJson)
        val fixed = allFixed(draft, customer, fees, nums)
        if (mode == BASIC) {
            return if (fixed.isEmpty()) Decision("send", draft, "fixed checks passed")
            else Decision("hold", draft, fixed.joinToString("; "), fixed.first().substringBefore(':'))
        }
        val key = prefs.apiKey("claude").trim()
        if (key.isBlank()) return Decision("hold", draft, "No reviewer connected (connect Claude in AI setup) – held so nothing goes out unchecked")
        var text = draft
        var round = 0
        var lastWhy = ""
        var lastCat = ""
        while (true) {
            val f = allFixed(text, customer, fees, nums)
            val v = try { review(prefs, key, system, customer, context, text, chat, provider, f) } catch (e: Exception) {
                return Decision("hold", text, "Reviewer not reachable (" + AutoReplyLog.scrub(e.message ?: "error") + ") – held for you", rounds = round)
            } ?: return Decision("hold", text, "The reviewer's answer was not valid – held for you", rounds = round)
            // a fixed-check problem always counts as material, whatever the reviewer said
            val verdict = if (f.isNotEmpty() && v.verdict != "material") "material" else v.verdict
            val why = listOf(v.why, f.joinToString("; ")).filter { it.isNotBlank() }.joinToString(" | ")
            val corrected = v.corrected.trim()
            when (decide(mode, verdict, corrected.isNotEmpty() && corrected != text, round)) {
                "send" -> return Decision(if (round == 0) "send" else "revised", text,
                    if (round == 0) "approved by the reviewer" else "corrected by the reviewer: $lastWhy", lastCat.ifBlank { v.category }, rounds = round)
                "revise" -> { lastWhy = why; lastCat = v.category; text = corrected; round++ }
                else -> return Decision("hold", text, why.ifBlank { "the reviewer found a $verdict problem" }, v.category, corrected, round)
            }
        }
    }

    private fun review(prefs: Prefs, key: String, system: String, customer: String, context: String, draft: String,
                       chat: String, provider: String, fixed: List<String>): ReplyReviewLogic.Verdict? {
        val sys = ReplyReviewLogic.reviewerSystem(system)
            .replace("and they were ALREADY SENT.", "and they have NOT been sent yet: your verdict decides whether they go out.")
        val item = ReplyReviewLogic.Item("pre", System.currentTimeMillis(), chat, null, null, customer, context, draft,
            provider, "", ReplyReviewLogic.language(customer), "pre-send check")
        val note = if (fixed.isEmpty()) "" else "\nAutomatic checks already found: " + fixed.joinToString("; ") + ". Fix these in corrected_reply."
        val msg = ReplyReviewLogic.batchMessage(listOf(item))
            .replace("Review these 1 replies (sent during one hour).", "Review this draft reply BEFORE it is sent.") + note
        val raw = AiClient.askDirect("claude", key, prefs.reviewModel, sys, listOf(AiClient.Msg("user", msg)), maxTokens = 1500)
        return try { ReplyReviewLogic.parseVerdicts(raw).firstOrNull() } catch (_: Exception) { null }
    }
}
