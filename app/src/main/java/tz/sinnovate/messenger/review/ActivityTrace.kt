/*
 * File: ActivityTrace.kt
 * Purpose: AUD-01 (A083) – the observable execution record behind every AI auto-reply ("AI Activity Inspector").
 * What it does: For each reply attempt the engine (WaListenerService) writes steps in order:
 *               Customer message → Conversation context → Photo / image → Gemini consultation → SVT knowledge →
 *               Instructions and lessons → Draft reply (provider, time, fallback) → Validation → Independent review →
 *               Revisions → Sending outcome, and the Post-send supervisor result is joined from Reply review (A060)
 *               when the trace is shown. Each step has a status: OK, FAIL, SKIP, INFO or NOT_BUILT (a control that does
 *               not exist yet, named with its requirement ID, so a gap is visible instead of hidden). firstFailure()
 *               tells exactly where an attempt went wrong.
 *               Only observable evidence is stored: texts the customer and the AI exchanged, provider names, timings,
 *               source dates and sizes. No API keys, no full system prompt, no private model reasoning.
 *               Kept on the phone only (files/activity_traces.json): newest 300 traces, at most 14 days.
 *               Pure rules (keep, firstFailure, outcomeOf) are mirrored by tools/test_activity_inspector_a083.py.
 * Created: 2026-12-15 (A083)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object ActivityTrace {
    const val MAX = 300
    const val KEEP_MS = 14L * 24 * 3_600_000
    private const val FILE = "activity_traces.json"

    // step kinds, in the order they normally happen
    const val K_MESSAGE = "message"
    const val K_CONTEXT = "context"
    const val K_IMAGE = "image"
    const val K_GEMINI = "gemini"
    const val K_KNOWLEDGE = "knowledge"
    const val K_INSTRUCTIONS = "instructions"
    const val K_DRAFT = "draft"
    const val K_VALIDATION = "validation"
    const val K_REVIEW = "review"
    const val K_REVISION = "revision"
    const val K_SEND = "send"
    const val K_SUPERVISOR = "supervisor"

    const val OK = "OK"
    const val FAIL = "FAIL"
    const val SKIP = "SKIP"
    const val INFO = "INFO"
    const val NOT_BUILT = "NOT_BUILT"

    // outcomes
    const val O_RUNNING = "running"
    const val O_SENT = "sent"
    const val O_DRAFT = "draft"
    const val O_FAILED = "failed"
    const val O_SKIPPED = "skipped"

    data class Step(val kind: String, val status: String, val title: String, val detail: String, val at: Long)
    data class Trace(val id: String, val start: Long, val chat: String, val source: String,
                     val steps: List<Step>, val outcome: String = O_RUNNING, val outcomeDetail: String = "",
                     val reply: String = "", val provider: String = "", val end: Long = 0L)

    fun kindLabel(k: String): String = when (k) {
        K_MESSAGE -> "Customer message"
        K_CONTEXT -> "Conversation context"
        K_IMAGE -> "Photo / image"
        K_GEMINI -> "Gemini consultation"
        K_KNOWLEDGE -> "SVT knowledge"
        K_INSTRUCTIONS -> "Instructions and lessons"
        K_DRAFT -> "Draft reply"
        K_VALIDATION -> "Validation"
        K_REVIEW -> "Independent review"
        K_REVISION -> "Revision"
        K_SEND -> "Sending"
        K_SUPERVISOR -> "Post-send supervisor"
        else -> k
    }

    fun outcomeLabel(o: String): String = when (o) {
        O_SENT -> "Sent"
        O_DRAFT -> "Draft written"
        O_FAILED -> "Failed"
        O_SKIPPED -> "Not sent (held)"
        else -> "In progress"
    }

    // ---------------- pure rules ----------------

    // Newest first, at most MAX, none older than KEEP_MS
    fun keep(list: List<Trace>, now: Long): List<Trace> =
        list.filter { now - it.start <= KEEP_MS }.sortedByDescending { it.start }.take(MAX)

    // Where did it go wrong? The first FAIL step (null = no failure)
    fun firstFailure(t: Trace): Step? = t.steps.firstOrNull { it.status == FAIL }

    // An outcome from the sending text the engine reports
    fun outcomeOf(sendMsg: String): String = when {
        sendMsg == "Sent" || sendMsg.startsWith("Sent:") -> O_SENT
        sendMsg.startsWith("Reply written") -> O_DRAFT
        else -> O_FAILED
    }

    fun short(s: String, n: Int = 1500): String = if (s.length <= n) s else s.take(n) + "…"

    // ---------------- storage ----------------

    private val lock = Any()
    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, FILE)

    private fun stepJson(s: Step) = JSONObject().put("k", s.kind).put("s", s.status).put("t", s.title).put("d", s.detail).put("at", s.at)
    private fun stepOf(o: JSONObject) = Step(o.optString("k"), o.optString("s"), o.optString("t"), o.optString("d"), o.optLong("at"))

    private fun traceJson(t: Trace) = JSONObject().put("id", t.id).put("start", t.start).put("chat", t.chat)
        .put("source", t.source).put("outcome", t.outcome).put("od", t.outcomeDetail).put("reply", t.reply)
        .put("provider", t.provider).put("end", t.end)
        .put("steps", JSONArray().apply { t.steps.forEach { put(stepJson(it)) } })

    private fun traceOf(o: JSONObject): Trace {
        val a = o.optJSONArray("steps") ?: JSONArray()
        return Trace(o.optString("id"), o.optLong("start"), o.optString("chat"), o.optString("source"),
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::stepOf) },
            o.optString("outcome", O_RUNNING), o.optString("od"), o.optString("reply"), o.optString("provider"), o.optLong("end"))
    }

    fun all(ctx: Context): List<Trace> = synchronized(lock) {
        try {
            val f = file(ctx)
            if (!f.exists()) emptyList() else {
                val a = JSONArray(f.readText())
                (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(::traceOf) }
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun save(ctx: Context, list: List<Trace>) {
        val a = JSONArray()
        keep(list, System.currentTimeMillis()).forEach { a.put(traceJson(it)) }
        val f = file(ctx)
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(a.toString())
        if (!tmp.renameTo(f)) { f.writeText(a.toString()); tmp.delete() }
    }

    private fun change(ctx: Context, id: String, edit: (Trace) -> Trace) {
        if (id.isBlank()) return
        try {
            synchronized(lock) {
                val list = all(ctx)
                val i = list.indexOfFirst { it.id == id }
                if (i < 0) return
                save(ctx, list.toMutableList().also { it[i] = edit(it[i]) })
            }
        } catch (_: Exception) { }
    }

    // [P001] A new reply attempt; returns its id ("" if it could not be stored – the reply still goes on)
    fun begin(ctx: Context, chat: String, source: String): String = try {
        val id = "T" + System.currentTimeMillis().toString(36) + UUID.randomUUID().toString().take(4)
        synchronized(lock) { save(ctx, all(ctx) + Trace(id, System.currentTimeMillis(), chat, source, emptyList())) }
        id
    } catch (_: Exception) { "" }

    // [P002] One step (never throws, never blocks the reply for long)
    fun step(ctx: Context, id: String, kind: String, status: String, title: String, detail: String = "") =
        change(ctx, id) { it.copy(steps = it.steps + Step(kind, status, title, short(detail), System.currentTimeMillis())) }

    // [P003] The end of the attempt
    fun finish(ctx: Context, id: String, outcome: String, detail: String, reply: String = "", provider: String = "") =
        change(ctx, id) {
            it.copy(outcome = outcome, outcomeDetail = short(detail, 400), reply = short(reply, 3000).ifBlank { it.reply },
                provider = provider.ifBlank { it.provider }, end = System.currentTimeMillis())
        }

    fun clear(ctx: Context) = synchronized(lock) { try { file(ctx).delete() } catch (_: Exception) { } }

    // [P004] The post-send supervisor's result for a sent reply (Reply review, A060), joined when shown
    fun supervisorStep(ctx: Context, t: Trace): Step {
        if (t.outcome != O_SENT) return Step(K_SUPERVISOR, SKIP, "Not reviewed", "Only sent replies are reviewed after sending.", 0)
        val r = try { ReplyReview.resultFor(ctx, t.chat, t.reply) } catch (_: Exception) { null }
        return when {
            r == null -> Step(K_SUPERVISOR, INFO, "Waiting for the hourly Reply review (Claude)",
                "Reply review checks sent replies every hour; the result shows here afterwards.", 0)
            r.verdict.isBlank() -> Step(K_SUPERVISOR, INFO, "Queued for the hourly Reply review (Claude)", "", 0)
            r.verdict == "ok" -> Step(K_SUPERVISOR, OK, "Claude found no mistake", r.why, r.reviewedAt)
            r.verdict == "minor" -> Step(K_SUPERVISOR, INFO, "Claude found a minor point: " + ReplyReviewLogic.categoryLabel(r.category), r.why, r.reviewedAt)
            else -> Step(K_SUPERVISOR, FAIL, "Claude found a material mistake: " + ReplyReviewLogic.categoryLabel(r.category),
                r.why + if (r.corrected.isNotBlank()) "\n\nCorrected reply: " + r.corrected else "", r.reviewedAt)
        }
    }
}
