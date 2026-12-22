/*
 * File: IntakeInterview.kt
 * Purpose: SIN-A06 Phase 1 (SIN-ASG-A06-001) – Pure deterministic, rules-based bilingual
 *          interview engine for Business Registration Intake.
 * What it does:
 *   - Asks ONE question at a time in English or Kiswahili (Q01–Q03 only; Q04 is ERP-only).
 *   - Skips irrelevant questions (new Mainland business skips Q02 & Q04; Zanzibar→Mainland
 *     asks Q02 & Q03 when unknown and defers Q04 to SVT ERP).
 *   - Reuses clearly confirmed answers and supports interruption / resume without repeating them.
 *   - Lets the client edit any answer on the summary screen, automatically recalculating the
 *     route and requiring re-confirmation.
 *   - Handles ambiguity by re-prompting ONCE, then referring to a Sinnovate Officer (no guessing).
 *   - Detects sensitive inputs (IDs, NIDA, TIN, passport, ownership/shareholders, documents)
 *     and blocks them WITHOUT echoing, storing, logging, or sending to AI — showing a safe
 *     redirect to SVT ERP without promising deletion from WhatsApp.
 * Guardrails: No final registration advice from AI; rules select every next step; fictional data only.
 */
package tz.sinnovate.messenger

enum class InterviewStage(val code: String) {
    IN_PROGRESS("in_progress"),
    SUMMARY_REVIEW("summary_review"),
    CONFIRMED("confirmed"),
    OFFICER_REFERRAL("officer_referral")
}

data class SensitiveCheckResult(
    val blocked: Boolean,
    val category: String? = null
)

object SensitiveInputGuard {
    // Matches Tanzania NIDA (20 digits, plain or hyphenated YYYYMMDD-XXXXX-XXXXX-XX)
    private val NIDA_PATTERN = Regex("\\b\\d{8}-?\\d{5}-?\\d{5}-?\\d{2}\\b|\\b\\d{20}\\b")
    // Matches TIN (9 digits, e.g. 123-456-789 or TIN 123456789)
    private val TIN_PATTERN = Regex("\\b\\d{3}-\\d{3}-\\d{3}\\b|\\btin\\s*[:#]?\\s*\\d{6,12}\\b", RegexOption.IGNORE_CASE)
    // Matches passport-like codes when preceded by passport/pasipoti or standard prefix+digits
    private val PASSPORT_PATTERN = Regex("\\b(passport|pasipoti)\\b|\\b[A-Z]{2}\\d{6,8}\\b", RegexOption.IGNORE_CASE)
    private val ID_KEYWORDS = listOf(
        "nida", "national id", "kitambulisho", "nin", "id number", "namba ya kitambulisho",
        "voter id", "driving license", "leseni ya udereva"
    )
    private val OWNERSHIP_KEYWORDS = listOf(
        "shareholder", "shareholding", "beneficial owner", "ownership percentage", "wamiliki",
        "mmiliki halisi", "hisa", "asilimia", "% share", "director list", "wakurugenzi"
    )
    private val DOCUMENT_KEYWORDS = listOf(
        ".pdf", ".jpg", ".jpeg", ".png", ".docx", "attached", "attachment", "nimeambatanisha",
        "cheti cha usajili", "certificate of incorporation", "memorandum", "articles of association",
        "upload my id", "sending my id", "tuma cheti"
    )

    fun check(rawInput: String): SensitiveCheckResult {
        val text = rawInput.trim()
        if (text.isEmpty()) return SensitiveCheckResult(false)
        val lower = text.lowercase()
        if (NIDA_PATTERN.containsMatchIn(text)) return SensitiveCheckResult(true, "id_number")
        if (TIN_PATTERN.containsMatchIn(text)) return SensitiveCheckResult(true, "tax_id")
        if (PASSPORT_PATTERN.containsMatchIn(text)) return SensitiveCheckResult(true, "passport")
        if (ID_KEYWORDS.any { lower.contains(it) }) return SensitiveCheckResult(true, "id_reference")
        if (OWNERSHIP_KEYWORDS.any { lower.contains(it) }) return SensitiveCheckResult(true, "ownership_details")
        if (DOCUMENT_KEYWORDS.any { lower.contains(it) }) return SensitiveCheckResult(true, "document_upload")
        return SensitiveCheckResult(false)
    }

    fun redirectMessage(lang: IntakeLang): String =
        if (lang == IntakeLang.KS) {
            "Tafadhali usitume namba za vitambulisho (NIDA/TIN/Pasipoti), taarifa za umiliki/hisa, au nyaraka kupitia WhatsApp au SINNOGRAM. Taarifa hizo hazijahifadhiwa hapa. Zitawasilishwa kwa usalama ndani ya SVT ERP pekee itakapowashwa. Kumbuka: SINNOGRAM haiwezi kufuta ujumbe uliokwisha kutumwa kwenye WhatsApp."
        } else {
            "Please do not share IDs (NIDA/TIN/Passport), ownership/shareholding details, or documents in WhatsApp or SINNOGRAM. That input was not stored or echoed here. Submit sensitive details only inside SVT ERP once enabled. Note: SINNOGRAM cannot delete messages already sent in WhatsApp."
        }
}

data class InterviewState(
    val sessionId: String,
    val lang: IntakeLang = IntakeLang.EN,
    val answers: Map<String, String> = emptyMap(),
    val ambiguousRetries: Map<String, Int> = emptyMap(),
    val stage: InterviewStage = InterviewStage.IN_PROGRESS,
    val routeCode: String? = null,
    val interrupted: Boolean = false,
    val pausedAtQuestionId: String? = null,
    val officerReferralReason: String? = null,
    val lastNotice: String? = null,
    val sensitiveBlockedCount: Int = 0,
    val confirmedCaseRef: String? = null
)

object IntakeInterview {

    fun start(
        sessionId: String,
        lang: IntakeLang = IntakeLang.EN,
        preConfirmedAnswers: Map<String, String> = emptyMap()
    ): InterviewState {
        // Only allowlisted SINNOGRAM questions (Q01–Q03) may ever enter answers.
        val clean = LinkedHashMap<String, String>()
        for ((k, v) in preConfirmedAnswers) {
            val q = IntakeQuestionBank.findSinnogramQuestion(k) ?: continue
            if (q.options.any { it.code == v }) {
                clean[k] = v
            }
        }
        // If new_business is already confirmed, Q02 is irrelevant and must be skipped/removed.
        if (clean[IntakeQuestionBank.Q01_ID] == "new_business") {
            clean.remove(IntakeQuestionBank.Q02_ID)
        }
        val base = InterviewState(sessionId = sessionId, lang = lang, answers = clean)
        return evaluateState(base)
    }

    fun switchLanguage(state: InterviewState, lang: IntakeLang): InterviewState =
        state.copy(lang = lang, lastNotice = null)

    /**
     * Pure rule selector: returns the single next unanswered SINNOGRAM question, or null when
     * the interview is at SUMMARY_REVIEW, CONFIRMED, or OFFICER_REFERRAL.
     * Strictly NEVER returns Q04 (SVT ERP only).
     */
    fun nextQuestion(state: InterviewState): IntakeQuestion? {
        if (state.stage != InterviewStage.IN_PROGRESS) return null
        val q1 = state.answers[IntakeQuestionBank.Q01_ID]
            ?: return IntakeQuestionBank.Q01

        if (q1 == "expanding_existing") {
            val q2 = state.answers[IntakeQuestionBank.Q02_ID]
                ?: return IntakeQuestionBank.Q02
            if (q2 == "outside_tanzania") return null
        }

        if (state.answers[IntakeQuestionBank.Q03_ID] == null) {
            return IntakeQuestionBank.Q03
        }
        return null
    }

    fun pause(state: InterviewState): InterviewState {
        if (state.stage != InterviewStage.IN_PROGRESS) return state
        val q = nextQuestion(state)
        val msg = if (state.lang == IntakeLang.KS) {
            "Mahojiano yamesimamishwa kwa muda. Majibu yaliyothibitishwa yamehifadhiwa na hayataulizwa tena ukirejea."
        } else {
            "Interview paused. Confirmed answers are kept and will not be asked again when you resume."
        }
        return state.copy(interrupted = true, pausedAtQuestionId = q?.id, lastNotice = msg)
    }

    fun resume(state: InterviewState): InterviewState {
        if (!state.interrupted) return state
        val q = nextQuestion(state)
        val msg = if (state.lang == IntakeLang.KS) {
            if (q != null) "Tunaendelea pale tulipoishia (${q.id}) bila kurudia majibu yaliyothibitishwa."
            else "Tunaendelea na muhtasari wako."
        } else {
            if (q != null) "Resuming where we left off (${q.id}) without repeating confirmed answers."
            else "Resuming at your summary."
        }
        return state.copy(interrupted = false, pausedAtQuestionId = null, lastNotice = msg)
    }

    // Whole-word negation cues (EN + KS), compared as whole tokens, never as substrings.
    private val NEGATION_TOKENS = setOf(
        "no", "not", "nope", "never", "neither", "nor", "without", "dont", "don't", "doesnt", "doesn't",
        "isnt", "isn't", "cannot", "cant", "can't", "wont", "won't",
        "hapana", "si", "sio", "siyo", "sivyo", "bila", "wala", "la"
    )
    // Contrast words end the scope of an earlier negation ("not expanding, but starting new").
    private val CONTRAST_TOKENS = setOf("but", "however", "rather", "instead", "lakini", "bali", "ila", "badala")
    private val BARE_NEGATIVE_TOKENS = setOf(
        "no", "nope", "nah", "not", "hapana", "la", "siyo", "sio", "sivyo", "none", "neither"
    )
    private val FILLER_TOKENS = setOf("thanks", "thank", "you", "please", "tafadhali", "asante", "it", "is", "that")
    private val TOKEN_RE = Regex("[a-z0-9']+")

    private fun tokenize(text: String): List<String> =
        TOKEN_RE.findAll(text.lowercase().replace('\u2019', '\'')).map { it.value }.toList()

    /** True when the reply is only a bare negative such as "no", "No.", "hapana", "nope" or "la". */
    fun isBareNegative(rawInput: String): Boolean {
        val tokens = tokenize(rawInput).filter { it !in FILLER_TOKENS }
        return tokens.isNotEmpty() && tokens.all { it in BARE_NEGATIVE_TOKENS }
    }

    private fun keywordRegex(keyword: String): Regex {
        val parts = tokenize(keyword).map { Regex.escape(it) }
        return Regex("(?<![a-z0-9])" + parts.joinToString("[\\s\\-]+") + "(?![a-z0-9])")
    }

    // Swahili negative verb forms: negative subject prefix (si-/hatu-/ha-/hawa-/hu-/ham-/haku-)
    // attached to the verb, with the final vowel changing to -i, e.g. "si-panu-i" = "I am not expanding".
    // They are single tokens, so the standalone negation cues above never see them.
    private val KS_NEG_EXPANSION_VERB = Regex("^(si|hatu|ha|hawa|hu|ham|haku|hawaku|hatuku|siku)panu[ai]$")
    private val KS_NEG_START_VERB = Regex("^(si|hatu|ha|hawa|hu|ham|haku|hawaku|hatuku|siku)anzish[ai]$")
    private val KS_NEG_OTHER_VERB = Regex("^(si|hatu|ha|hawa|hu|ham|haku|hawaku|hatuku|siku)(jisajili|badilishi|rekebishi)$")

    private data class KsNegVerbs(val deniesExpansion: Boolean, val deniesStart: Boolean, val otherNegativeVerb: Boolean)

    private fun clauseStartBefore(text: String, start: Int): Int {
        var clauseStart = 0
        for (sep in listOf(',', '.', ';', '!', '?')) {
            val idx = text.lastIndexOf(sep, start - 1)
            if (idx + 1 > clauseStart) clauseStart = idx + 1
        }
        return clauseStart
    }

    private fun clauseEndAfter(text: String, start: Int): Int {
        var end = text.length
        for (sep in listOf(',', '.', ';', '!', '?')) {
            val idx = text.indexOf(sep, start)
            if (idx in 0 until end) end = idx
        }
        return end
    }

    /** Swahili negative verb forms in the clause containing [start] (contrast words cancel them). */
    private fun ksNegativeVerbsInClause(text: String, start: Int): KsNegVerbs {
        val clause = text.substring(clauseStartBefore(text, start), clauseEndAfter(text, start))
        return scanKsNegativeVerbs(clause)
    }

    private fun scanKsNegativeVerbs(clause: String): KsNegVerbs {
        var expansion = false
        var start = false
        var other = false
        val toks = tokenize(clause)
        for ((i, tok) in toks.withIndex()) {
            // "sipanui lakini ..." – a contrast after the negative verb ends its scope.
            if (toks.drop(i + 1).any { it in CONTRAST_TOKENS }) continue
            if (KS_NEG_EXPANSION_VERB.matches(tok)) expansion = true
            else if (KS_NEG_START_VERB.matches(tok)) start = true
            else if (KS_NEG_OTHER_VERB.matches(tok)) other = true
        }
        return KsNegVerbs(expansion, start, other)
    }

    /** Detects Swahili negative verb forms anywhere in the reply (each clause scanned separately). */
    private fun detectKsNegativeVerbs(text: String): KsNegVerbs {
        var expansion = false
        var start = false
        var other = false
        for (clause in text.split(',', '.', ';', '!', '?')) {
            val r = scanKsNegativeVerbs(clause)
            expansion = expansion || r.deniesExpansion
            start = start || r.deniesStart
            other = other || r.otherNegativeVerb
        }
        return KsNegVerbs(expansion, start, other)
    }

    private data class KeywordHit(val optionCode: String, val negated: Boolean)

    /**
     * A keyword hit is negated when a negation cue appears earlier in the same clause
     * (clauses split on , . ; ! ?) without a contrast word in between.
     */
    private fun isNegatedAt(text: String, start: Int): Boolean {
        var clauseStart = 0
        for (sep in listOf(',', '.', ';', '!', '?')) {
            val idx = text.lastIndexOf(sep, start - 1)
            if (idx + 1 > clauseStart) clauseStart = idx + 1
        }
        val before = tokenize(text.substring(clauseStart, start))
        for (tok in before.reversed()) {
            if (tok in CONTRAST_TOKENS) return false
            if (tok in NEGATION_TOKENS) return true
        }
        return false
    }

    /**
     * Parses a client's answer to a single question. Returns the matched option code,
     * or null if ambiguous / mixed / uncertain / negated (never guesses).
     * Review fix (Dot, SIN-A06 Phase 1): keywords match on whole words only, a bare
     * "no" / "hapana" is always ambiguous, and a negated keyword ("not expanding",
     * "not a new business", "si mpya", "si kupanua") never selects the option it negates.
     * When only negated mentions remain, the answer is ambiguous (one re-prompt, then
     * Sinnovate Officer referral) rather than guessed as the opposite branch.
     */
    fun parseOption(question: IntakeQuestion, rawInput: String): String? {
        val text = rawInput.trim().lowercase()
        if (text.isEmpty()) return null

        // Explicit uncertainty phrases are always treated as ambiguous (never guessed).
        val unsurePhrases = listOf(
            "not sure", "unsure", "maybe", "don't know", "dont know", "either",
            "sina uhakika", "labda", "sijui", "vyovyote"
        )
        if (unsurePhrases.any { text.contains(it) }) return null

        // Exact option code or 1-based option index (explicit choices).
        question.options.firstOrNull { it.code == text }?.let { return it.code }
        val asNumber = text.toIntOrNull()
        if (asNumber != null && asNumber in 1..question.options.size) {
            return question.options[asNumber - 1].code
        }

        // A bare "no" / "hapana" never selects a branch.
        if (isBareNegative(text)) return null

        val exactLabel = question.options.firstOrNull {
            it.enLabel.lowercase() == text || it.ksLabel.lowercase() == text
        }
        if (exactLabel != null) return exactLabel.code

        val hits = ArrayList<KeywordHit>()
        for (opt in question.options) {
            for (kw in opt.keywords) {
                for (m in keywordRegex(kw).findAll(text)) {
                    val clauseNeg = ksNegativeVerbsInClause(text, m.range.first)
                    val deniedByVerb = (opt.code == "expanding_existing" && clauseNeg.deniesExpansion) ||
                        (opt.code == "new_business" && clauseNeg.deniesStart)
                    hits.add(KeywordHit(opt.code, isNegatedAt(text, m.range.first) || deniedByVerb))
                }
            }
        }
        val positive = hits.filter { !it.negated }.map { it.optionCode }.toMutableSet()
        val negated = hits.filter { it.negated }.map { it.optionCode }.toMutableSet()

        // Swahili negative verb forms (review correction): "Sipanui biashara iliyopo" = "I am not
        // expanding an existing business". The negative prefix lives inside the verb token, and
        // "iliyopo"/"biashara iliyopo" otherwise looks like an expansion keyword, so without this
        // the reply was routed to expansion. A negated expansion verb denies expansion (and its
        // object "iliyopo"); a negated starting verb denies new business.
        val ksNeg = detectKsNegativeVerbs(text)
        // (Keyword hits inside a clause with such a verb were already marked negated above, so a
        // positive mention in another clause, e.g. "sipanui, lakini tunapanua ...", still counts.)
        if (ksNeg.deniesExpansion && "expanding_existing" !in positive) negated.add("expanding_existing")
        if (ksNeg.deniesStart && "new_business" !in positive) negated.add("new_business")
        if (ksNeg.otherNegativeVerb && positive.isEmpty()) return null
        if (question.id == IntakeQuestionBank.Q01_ID && positive.isEmpty()) {
            // Q01 is binary: denying one option uniquely determines the other (non-expansion) path.
            if (ksNeg.deniesExpansion && "new_business" !in negated) return "new_business"
            // "sianzishi" (not starting) could mean expansion, but negated answers are never routed
            // to expansion (review rule), so it falls through to focused clarification.
        }
        if (ksNeg.deniesExpansion || ksNeg.deniesStart) {
            // Q02/Q03 (multiple remaining options) or both options denied: focused clarification.
            if (positive.isEmpty()) return null
        }

        // Only negated mentions (e.g. "no, not expanding", "not a new business", "si kupanua"): ambiguous.
        if (positive.isEmpty()) return null

        // Special handling for Q03: a non-negated "both" / "mainland and zanzibar" means both.
        if (question.id == IntakeQuestionBank.Q03_ID && "both_mainland_zanzibar" in positive) {
            return "both_mainland_zanzibar"
        }
        // e.g. "not expanding, starting new": exactly one non-negated option remains.
        return if (positive.size == 1) positive.first() else null
    }

    fun submitAnswer(state: InterviewState, rawInput: String): InterviewState {
        // 1. Sensitive input guard FIRST — never echo, store, log, or send to AI.
        val sensitive = SensitiveInputGuard.check(rawInput)
        if (sensitive.blocked) {
            return state.copy(
                lastNotice = SensitiveInputGuard.redirectMessage(state.lang),
                sensitiveBlockedCount = state.sensitiveBlockedCount + 1
            )
        }

        val active = if (state.interrupted) state.copy(interrupted = false, pausedAtQuestionId = null) else state
        val q = nextQuestion(active) ?: return active

        val parsed = parseOption(q, rawInput)
        if (parsed == null) {
            val prevRetries = active.ambiguousRetries[q.id] ?: 0
            return if (prevRetries == 0) {
                val opts = q.options.mapIndexed { idx, o -> "${idx + 1}) ${o.label(active.lang)}" }.joinToString("  ·  ")
                val reprompt = if (active.lang == IntakeLang.KS) {
                    "Sijaelewa jibu lako vizuri. Tafadhali chagua moja kati ya haya: $opts"
                } else {
                    "I want to be sure I understood correctly. Please choose one option: $opts"
                }
                active.copy(
                    ambiguousRetries = active.ambiguousRetries + (q.id to 1),
                    lastNotice = reprompt
                )
            } else {
                referToOfficer(
                    active.copy(ambiguousRetries = active.ambiguousRetries + (q.id to prevRetries + 1)),
                    reason = "Ambiguous answer on ${q.id} after re-prompt"
                )
            }
        }

        val updatedAnswers = LinkedHashMap(active.answers)
        updatedAnswers[q.id] = parsed
        if (q.id == IntakeQuestionBank.Q01_ID && parsed == "new_business") {
            updatedAnswers.remove(IntakeQuestionBank.Q02_ID)
        }
        val next = active.copy(
            answers = updatedAnswers,
            ambiguousRetries = active.ambiguousRetries - q.id,
            lastNotice = null
        )
        return evaluateState(next)
    }

    /**
     * Allows correcting any previously confirmed answer (Q01, Q02, or Q03) and recalculates
     * the route and required follow-up questions cleanly.
     */
    fun correctAnswer(state: InterviewState, questionId: String, newRawInput: String): InterviewState {
        // Guard sensitive inputs even during edits.
        val sensitive = SensitiveInputGuard.check(newRawInput)
        if (sensitive.blocked) {
            return state.copy(
                lastNotice = SensitiveInputGuard.redirectMessage(state.lang),
                sensitiveBlockedCount = state.sensitiveBlockedCount + 1
            )
        }
        val q = IntakeQuestionBank.findSinnogramQuestion(questionId)
            ?: return state // Strictly rejects Q04 or unknown IDs

        val parsed = parseOption(q, newRawInput)
        if (parsed == null) {
            val msg = if (state.lang == IntakeLang.KS) {
                "Marekebisho hayakueleweka. Tafadhali chagua jibu sahihi la ${q.id}."
            } else {
                "Could not match that correction. Please pick an approved option for ${q.id}."
            }
            return state.copy(lastNotice = msg)
        }

        val updated = LinkedHashMap(state.answers)
        updated[questionId] = parsed
        // Recalculate dependencies: switching Q01 to new_business drops irrelevant Q02.
        if (questionId == IntakeQuestionBank.Q01_ID && parsed == "new_business") {
            updated.remove(IntakeQuestionBank.Q02_ID)
        }
        val reset = state.copy(
            answers = updated,
            stage = InterviewStage.IN_PROGRESS,
            routeCode = null,
            officerReferralReason = null,
            confirmedCaseRef = null,
            lastNotice = if (state.lang == IntakeLang.KS) {
                "Jibu la $questionId limesasishwa na njia imekokotolewa upya."
            } else {
                "Updated $questionId and recalculated the intake route."
            }
        )
        return evaluateState(reset)
    }

    fun confirmSummary(state: InterviewState, store: IntakeCaseStore): Pair<InterviewState, IntakeCaseRecord?> {
        if (state.stage != InterviewStage.SUMMARY_REVIEW && state.stage != InterviewStage.CONFIRMED) {
            return state to null
        }
        val route = state.routeCode ?: return state to null
        if (route != IntakeHandoff.ROUTE_NEW_MAINLAND && route != IntakeHandoff.ROUTE_ZANZIBAR_TO_MAINLAND) {
            return state to null
        }
        val idempotencyKey = "${state.sessionId}:$route:${state.answers[IntakeQuestionBank.Q01_ID]}:${state.answers[IntakeQuestionBank.Q02_ID].orEmpty()}:${state.answers[IntakeQuestionBank.Q03_ID]}"
        val record = store.createOrGetCase(
            idempotencyKey = idempotencyKey,
            routeCode = route,
            language = state.lang,
            confirmedAnswers = state.answers
        )
        val confirmed = state.copy(
            stage = InterviewStage.CONFIRMED,
            confirmedCaseRef = record.caseRef,
            lastNotice = if (state.lang == IntakeLang.KS) {
                "Muhtasari umethibitishwa. Rejea ya kesi ya mfano: ${record.caseRef}."
            } else {
                "Summary confirmed. Mock case reference: ${record.caseRef}."
            }
        )
        return confirmed to record
    }

    private val SUMMARY_YES_TOKENS = setOf(
        "yes", "yeah", "yep", "y", "correct", "confirm", "confirmed", "ok", "okay", "right",
        "ndiyo", "ndio", "sawa", "sahihi", "thibitisha", "naam"
    )
    private val SUMMARY_NO_TOKENS = setOf(
        "no", "nope", "nah", "wrong", "incorrect", "change", "edit",         "hapana", "la", "siyo", "sio", "sivyo", "badili", "rekebisha", "marekebisho"
    )

    /**
     * Handles a typed reply to the summary confirmation question.
     * Review fix (Dot, SIN-A06 Phase 1): "no" / "hapana" (or any negated confirmation such as
     * "not correct" / "si sahihi") NEVER confirms or submits. It keeps the summary open so the
     * client can correct answers. Only a clear affirmative confirms; anything else asks again.
     */
    fun respondToSummary(
        state: InterviewState,
        rawInput: String,
        store: IntakeCaseStore
    ): Pair<InterviewState, IntakeCaseRecord?> {
        if (state.stage != InterviewStage.SUMMARY_REVIEW) return state to null
        val sensitive = SensitiveInputGuard.check(rawInput)
        if (sensitive.blocked) {
            return state.copy(
                lastNotice = SensitiveInputGuard.redirectMessage(state.lang),
                sensitiveBlockedCount = state.sensitiveBlockedCount + 1
            ) to null
        }
        val ks = state.lang == IntakeLang.KS
        val tokens = tokenize(rawInput)
        val hasNegation = tokens.any { it in NEGATION_TOKENS }
        val saysNo = tokens.any { it in SUMMARY_NO_TOKENS } || hasNegation ||
            rawInput.lowercase().contains("not correct") || rawInput.lowercase().contains("si sahihi")
        val saysYes = !saysNo && tokens.any { it in SUMMARY_YES_TOKENS }
        if (saysNo) {
            return state.copy(
                stage = InterviewStage.SUMMARY_REVIEW,
                lastNotice = if (ks)
                    "Sawa, hakuna kilichothibitishwa wala kuwasilishwa. Tafadhali chagua jibu unalotaka kurekebisha, kisha thibitisha muhtasari tena."
                else
                    "Okay, nothing was confirmed or submitted. Please choose the answer you want to correct, then confirm the summary again."
            ) to null
        }
        if (saysYes) return confirmSummary(state, store)
        return state.copy(
            lastNotice = if (ks)
                "Tafadhali jibu \"Ndiyo\" kuthibitisha au \"Hapana\" kurekebisha majibu."
            else
                "Please answer \"Yes\" to confirm or \"No\" to correct your answers."
        ) to null
    }

    fun referToOfficer(state: InterviewState, reason: String): InterviewState {
        val msg = if (state.lang == IntakeLang.KS) {
            "Kesi hii inahitaji mwongozo wa Afisa wa Sinnovate kabla ya kuendelea. Hakuna ubashiri uliofanywa na hakuna ushauri wa mwisho wa usajili uliotolewa."
        } else {
            "This case is referred to a Sinnovate Officer for review rather than guessing. No final registration advice or automatic filing has been issued."
        }
        return state.copy(
            stage = InterviewStage.OFFICER_REFERRAL,
            routeCode = IntakeHandoff.ROUTE_OFFICER_REVIEW,
            officerReferralReason = reason,
            lastNotice = msg
        )
    }

    private fun evaluateState(state: InterviewState): InterviewState {
        val q1 = state.answers[IntakeQuestionBank.Q01_ID]
        val q2 = state.answers[IntakeQuestionBank.Q02_ID]
        val q3 = state.answers[IntakeQuestionBank.Q03_ID]

        if (q1 == "expanding_existing" && q2 == "outside_tanzania") {
            return referToOfficer(state, "Expansion from outside Tanzania requires Sinnovate Officer review")
        }
        if (q1 == null) return state.copy(stage = InterviewStage.IN_PROGRESS)
        if (q1 == "expanding_existing" && q2 == null) return state.copy(stage = InterviewStage.IN_PROGRESS)
        if (q3 == null) return state.copy(stage = InterviewStage.IN_PROGRESS)

        // All required SINNOGRAM questions answered — compute route deterministically.
        return when {
            q1 == "new_business" && q3 == "mainland" ->
                state.copy(
                    stage = InterviewStage.SUMMARY_REVIEW,
                    routeCode = IntakeHandoff.ROUTE_NEW_MAINLAND
                )
            q1 == "expanding_existing" && q2 == "zanzibar" && q3 == "mainland" ->
                state.copy(
                    stage = InterviewStage.SUMMARY_REVIEW,
                    routeCode = IntakeHandoff.ROUTE_ZANZIBAR_TO_MAINLAND
                )
            else ->
                referToOfficer(
                    state,
                    "Route ($q1 / ${q2 ?: "n/a"} -> $q3) is outside the Phase 1 pilot routes and requires Sinnovate Officer review"
                )
        }
    }

    fun routeLabel(routeCode: String?, lang: IntakeLang): String = when (routeCode) {
        IntakeHandoff.ROUTE_NEW_MAINLAND ->
            if (lang == IntakeLang.KS) "Biashara mpya Tanzania Bara (Q02 & Q04 zimerukwa)"
            else "New Tanzania Mainland business (Q02 & Q04 skipped)"
        IntakeHandoff.ROUTE_ZANZIBAR_TO_MAINLAND ->
            if (lang == IntakeLang.KS) "Upanuzi wa kampuni ya Zanzibar kwenda Tanzania Bara (Q04 ya umiliki itaulizwa ndani ya SVT ERP pekee)"
            else "Zanzibar company expanding to Tanzania Mainland (Q04 ownership deferred to SVT ERP only)"
        IntakeHandoff.ROUTE_OFFICER_REVIEW ->
            if (lang == IntakeLang.KS) "Rufaa kwa Afisa wa Sinnovate"
            else "Sinnovate Officer referral"
        else -> if (lang == IntakeLang.KS) "Inaendelea…" else "In progress…"
    }

    fun optionLabel(questionId: String, optionCode: String, lang: IntakeLang): String {
        val q = IntakeQuestionBank.findSinnogramQuestion(questionId) ?: return optionCode
        return q.options.firstOrNull { it.code == optionCode }?.label(lang) ?: optionCode
    }

    fun buildSummaryLines(state: InterviewState): List<String> {
        val lines = ArrayList<String>()
        val lang = state.lang
        for (q in IntakeQuestionBank.SINNOGRAM_QUESTIONS) {
            val ans = state.answers[q.id] ?: continue
            val label = optionLabel(q.id, ans, lang)
            lines.add("${q.id}: ${q.prompt(lang)} → $label")
        }
        lines.add(
            (if (lang == IntakeLang.KS) "Njia iliyokokotolewa: " else "Computed route: ") +
                routeLabel(state.routeCode, lang)
        )
        if (state.routeCode == IntakeHandoff.ROUTE_ZANZIBAR_TO_MAINLAND) {
            lines.add(
                if (lang == IntakeLang.KS)
                    "Mpaka wa faragha: Swali la umiliki (Q04), vitambulisho, na nyaraka vitaombwa ndani ya SVT ERP pekee."
                else
                    "Privacy boundary: Ownership (Q04), IDs, and documents are collected inside SVT ERP only — never in SINNOGRAM or WhatsApp."
            )
        }
        lines.add(
            if (lang == IntakeLang.KS)
                "Kumbuka: Afisa wa Sinnovate hukagua njia na orodha ya mahitaji; hakuna usajili wa moja kwa moja."
            else
                "Note: A Sinnovate Officer reviews the route and checklist; no automatic advice or filing is issued."
        )
        return lines
    }
}
