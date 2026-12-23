/*
 * File: SampleMinutesSource.kt
 * Purpose: IN-002 – fictional sample minute threads for Ismail's inbox while the live sheet is disconnected.
 * What it does: Ships four made-up threads in the IN-002 format (summary fields, numbered minutes, source link
 *               on the first minute, statuses Open / Awaiting Ismail / Closed - Approved / Closed - Rejected).
 *               Replies and closes are stored as extra minutes on this phone only. Base minutes are never edited.
 *               No real sheet IDs, ownership papers or documents are included.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object SampleMinutesSource : MinutesInboxSource {
    const val FILE = "minutes_inbox_sample.json"

    private val lock = Any()

    override fun load(ctx: Context): MinutesInbox.Snapshot {
        val extras = readExtras(ctx)
        val threads = MinutesInbox.group(baseMinutes() + extras).map { thread ->
            thread.copy(minutes = MinutesInbox.sortMinutes(thread.minutes))
        }
        return MinutesInbox.Snapshot(
            threads = threads.sortedWith(compareByDescending<MinutesInbox.Thread> { MinutesInbox.needsIsmail(it) }
                .thenByDescending { it.last?.atMs ?: 0L }),
            sourceLabel = "Sample minutes (fictional)",
            live = false,
            note = "Live connection to the AI Inbox sheet is off. These threads are fictional samples in the minute-sheet format."
        )
    }

    override fun appendMinute(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot {
        val snap = load(ctx)
        val thread = snap.threads.firstOrNull { it.key == threadKey }
            ?: throw IllegalArgumentException("Unknown thread")
        if (MinutesInbox.isClosed(thread.status)) throw IllegalStateException("This thread is closed")
        writeExtra(ctx, minute.copy(threadKey = thread.key, subject = thread.subject, minuteNo = MinutesInbox.nextMinuteNo(thread)))
        return load(ctx)
    }

    override fun closeThread(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot {
        val snap = load(ctx)
        val thread = snap.threads.firstOrNull { it.key == threadKey }
            ?: throw IllegalArgumentException("Unknown thread")
        if (MinutesInbox.isClosed(thread.status)) throw IllegalStateException("This thread is already closed")
        writeExtra(ctx, minute.copy(threadKey = thread.key, subject = thread.subject, minuteNo = MinutesInbox.nextMinuteNo(thread)))
        return load(ctx)
    }

    fun seenKeys(ctx: Context): MutableSet<String> = synchronized(lock) {
        val o = read(ctx)
        val a = o.optJSONArray("seen") ?: JSONArray()
        (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toMutableSet()
    }

    fun markSeen(ctx: Context, keys: Collection<String>) = synchronized(lock) {
        val o = read(ctx)
        val set = seenKeysUnlocked(o)
        set.addAll(keys)
        o.put("seen", JSONArray(set.toList()))
        write(ctx, o)
    }

    fun notifiedKeys(ctx: Context): MutableSet<String> = synchronized(lock) {
        val o = read(ctx)
        val a = o.optJSONArray("notified") ?: JSONArray()
        (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toMutableSet()
    }

    fun markNotified(ctx: Context, keys: Collection<String>) = synchronized(lock) {
        val o = read(ctx)
        val set = notifiedKeysUnlocked(o)
        set.addAll(keys)
        o.put("notified", JSONArray(set.toList()))
        write(ctx, o)
    }

    fun minuteKey(m: MinutesInbox.Minute): String = m.threadKey + "#" + m.minuteNo + "#" + m.atMs

    private fun seenKeysUnlocked(o: JSONObject): MutableSet<String> {
        val a = o.optJSONArray("seen") ?: JSONArray()
        return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toMutableSet()
    }

    private fun notifiedKeysUnlocked(o: JSONObject): MutableSet<String> {
        val a = o.optJSONArray("notified") ?: JSONArray()
        return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toMutableSet()
    }

    private fun readExtras(ctx: Context): List<MinutesInbox.Minute> = synchronized(lock) {
        val a = read(ctx).optJSONArray("extras") ?: JSONArray()
        (0 until a.length()).mapNotNull { i -> fromJson(a.optJSONObject(i) ?: return@mapNotNull null) }
    }

    private fun writeExtra(ctx: Context, minute: MinutesInbox.Minute) = synchronized(lock) {
        val o = read(ctx)
        val a = o.optJSONArray("extras") ?: JSONArray()
        a.put(toJson(minute))
        o.put("extras", a)
        write(ctx, o)
    }

    private fun read(ctx: Context): JSONObject = try {
        val f = File(ctx.applicationContext.filesDir, FILE)
        if (f.exists()) JSONObject(f.readText()) else JSONObject()
    } catch (_: Exception) { JSONObject() }

    private fun write(ctx: Context, o: JSONObject) {
        File(ctx.applicationContext.filesDir, FILE).writeText(o.toString())
    }

    private fun toJson(m: MinutesInbox.Minute) = JSONObject()
        .put("threadKey", m.threadKey).put("subject", m.subject).put("minuteNo", m.minuteNo)
        .put("at", m.at).put("atMs", m.atMs).put("from", m.from).put("to", m.to)
        .put("message", m.message).put("nextActor", m.nextActor).put("nextAction", m.nextAction)
        .put("status", m.status).put("sourceLink", m.sourceLink).put("implementer", m.implementer)

    private fun fromJson(o: JSONObject) = MinutesInbox.Minute(
        threadKey = o.optString("threadKey"),
        subject = o.optString("subject"),
        minuteNo = o.optInt("minuteNo"),
        at = o.optString("at"),
        atMs = o.optLong("atMs"),
        from = o.optString("from"),
        to = o.optString("to"),
        message = o.optString("message"),
        nextActor = o.optString("nextActor"),
        nextAction = o.optString("nextAction"),
        status = o.optString("status"),
        sourceLink = o.optString("sourceLink"),
        implementer = o.optString("implementer")
    )

    // Fictional sample threads. Times are fixed so the list is stable in tests and screenshots.
    fun baseMinutes(): List<MinutesInbox.Minute> = listOf(
        m("sample-welcome", "Sample: welcome message wording", 1,
            "20 Dec 2026, 09:10 EAT", "Grok", "Claude",
            "Please check the sample welcome wording for the practice course page.",
            "Claude", "Say whether the wording is clear", MinutesInbox.STATUS_OPEN,
            "https://example.invalid/records/sample-welcome"),
        m("sample-welcome", "Sample: welcome message wording", 2,
            "20 Dec 2026, 10:02 EAT", "Claude", "Ismail",
            "The wording is clear. Proposed resolution: keep the short welcome as written.",
            "Ismail", "Approve or reject the short welcome", MinutesInbox.STATUS_AWAITING, ""),
        m("sample-language", "Sample: second language on a practice form", 1,
            "21 Dec 2026, 14:20 EAT", "Claude", "Grok",
            "Should the practice form offer a second language as well as English?",
            "Grok", "Reply with a view on the second language", MinutesInbox.STATUS_OPEN,
            "https://example.invalid/records/sample-language"),
        m("sample-checklist", "Sample: close the practice checklist", 1,
            "21 Dec 2026, 16:05 EAT", "Grok", "Claude",
            "The practice checklist items are all marked done in this sample.",
            "Claude", "Confirm the checklist or name what is missing", MinutesInbox.STATUS_OPEN,
            "https://example.invalid/records/sample-checklist"),
        m("sample-checklist", "Sample: close the practice checklist", 2,
            "22 Dec 2026, 08:40 EAT", "Claude", "Ismail",
            "Confirmed. Proposed resolution: close the practice checklist as complete.",
            "Ismail", "Close this thread as Approved or Rejected", MinutesInbox.STATUS_AWAITING, ""),
        m("sample-colours", "Sample: practice screen colours", 1,
            "18 Dec 2026, 11:00 EAT", "Claude", "Grok",
            "Use the sample teal header on the practice screen.",
            "Grok", "Agree or propose another sample colour", MinutesInbox.STATUS_OPEN,
            "https://example.invalid/records/sample-colours"),
        m("sample-colours", "Sample: practice screen colours", 2,
            "18 Dec 2026, 11:30 EAT", "Grok", "Claude",
            "Agreed. Proposed resolution: keep the sample teal header.",
            "Ismail", "Approve or reject the sample teal header", MinutesInbox.STATUS_AWAITING, ""),
        m("sample-colours", "Sample: practice screen colours", 3,
            "18 Dec 2026, 12:00 EAT", "Ismail", "Claude",
            "Approved. Claude implements the sample teal header.",
            "Claude", "Implement and add a minute with evidence", MinutesInbox.STATUS_APPROVED, "",
            implementer = "Claude"),
        m("sample-colours", "Sample: practice screen colours", 4,
            "18 Dec 2026, 15:10 EAT", "Claude", "Ismail",
            "Evidence: the practice screen header is teal in the sample build.",
            "", "None", MinutesInbox.STATUS_APPROVED, "", implementer = "Claude"),
        m("sample-hours", "Sample: practice opening hours line", 1,
            "19 Dec 2026, 09:00 EAT", "Grok", "Claude",
            "Add a sample opening-hours line to the practice page.",
            "Claude", "Say whether the sample line is needed", MinutesInbox.STATUS_OPEN,
            "https://example.invalid/records/sample-hours"),
        m("sample-hours", "Sample: practice opening hours line", 2,
            "19 Dec 2026, 09:45 EAT", "Claude", "Ismail",
            "Not needed. Proposed resolution: leave the practice page without an hours line.",
            "Ismail", "Approve or reject leaving the hours line out", MinutesInbox.STATUS_AWAITING, ""),
        m("sample-hours", "Sample: practice opening hours line", 3,
            "19 Dec 2026, 10:15 EAT", "Ismail", "Grok",
            "Rejected. Do not add the sample hours line.",
            "", "No further action", MinutesInbox.STATUS_REJECTED, "")
    )

    private fun m(
        key: String, subject: String, no: Int, at: String, from: String, to: String,
        message: String, next: String, action: String, status: String, source: String,
        implementer: String = ""
    ) = MinutesInbox.Minute(
        threadKey = key, subject = subject, minuteNo = no, at = at, atMs = MinutesInbox.parseAt(at),
        from = from, to = to, message = message, nextActor = next, nextAction = action,
        status = status, sourceLink = source, implementer = implementer
    )
}
