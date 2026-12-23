/*
 * File: MinutesInbox.kt
 * Purpose: IN-002 – Ismail's minutes inbox: one thread per subject, numbered minutes, one next actor.
 * What it does: Pure rules for the minute-sheet format. Groups rows into threads without depending on short
 *               thread IDs such as T-001. Highlights threads whose next actor is Ismail or whose status is
 *               Awaiting Ismail. Builds a new minute for a reply or a close; old minutes are never edited.
 *               Detects the original AI Inbox layout (Inbox ID / For AI) so those rows are left untouched.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

object MinutesInbox {
    const val OWNER = "Ismail"
    const val STATUS_OPEN = "Open"
    const val STATUS_AWAITING = "Awaiting Ismail"
    const val STATUS_APPROVED = "Closed - Approved"
    const val STATUS_REJECTED = "Closed - Rejected"
    val STATUSES = listOf(STATUS_OPEN, STATUS_AWAITING, STATUS_APPROVED, STATUS_REJECTED)
    val ACTORS = listOf("Ismail", "Grok", "Claude")

    data class Minute(
        val threadKey: String,
        val subject: String,
        val minuteNo: Int,
        val at: String,
        val atMs: Long,
        val from: String,
        val to: String,
        val message: String,
        val nextActor: String,
        val nextAction: String,
        val status: String,
        val sourceLink: String,
        val implementer: String = ""
    )

    data class Thread(
        val key: String,
        val subject: String,
        val minutes: List<Minute>
    ) {
        val last: Minute? get() = minutes.lastOrNull()
        val status: String get() = last?.status ?: STATUS_OPEN
        val nextActor: String get() = last?.nextActor ?: ""
        val nextAction: String get() = last?.nextAction ?: ""
        val sourceLink: String get() = minutes.firstOrNull()?.sourceLink ?: ""
        val resolution: String get() = last?.message ?: ""
        val implementer: String get() = minutes.lastOrNull { it.implementer.isNotBlank() }?.implementer
            ?: last?.implementer ?: ""
    }

    data class Snapshot(
        val threads: List<Thread>,
        val sourceLabel: String,
        val live: Boolean,
        val note: String = ""
    )

    fun isClosed(status: String): Boolean {
        val s = status.trim()
        return s.equals(STATUS_APPROVED, true) || s.equals(STATUS_REJECTED, true) ||
            s.startsWith("Closed", true)
    }

    fun isOwner(name: String): Boolean = name.trim().equals(OWNER, true)

    // A thread needs Ismail when it is still open and either he is named next or the status says so.
    fun needsIsmail(thread: Thread): Boolean {
        if (isClosed(thread.status)) return false
        return isOwner(thread.nextActor) || thread.status.trim().equals(STATUS_AWAITING, true)
    }

    fun needsIsmail(minute: Minute): Boolean {
        if (isClosed(minute.status)) return false
        return isOwner(minute.to) || isOwner(minute.nextActor) ||
            minute.status.trim().equals(STATUS_AWAITING, true)
    }

    fun waitingLabel(now: Long, atMs: Long, atText: String): String {
        if (atMs <= 0L) return atText.ifBlank { "time unknown" }
        val m = ((now - atMs) / 60_000L).coerceAtLeast(0)
        return when {
            m < 1 -> "just now"
            m < 60 -> "$m min"
            m < 24 * 60 -> "${m / 60} h"
            m < 48 * 60 -> "1 day"
            else -> "${m / (24 * 60)} days"
        }
    }

    fun nextMinuteNo(thread: Thread): Int = (thread.minutes.maxOfOrNull { it.minuteNo } ?: 0) + 1

    fun sortMinutes(minutes: List<Minute>): List<Minute> =
        minutes.sortedWith(compareBy({ it.minuteNo }, { it.atMs }, { it.at }))

    // Group rows into threads. A Thread column is used when present; otherwise Subject; otherwise a new
    // thread starts when the minute number returns to 1. Short IDs such as T-001 are never required.
    fun group(rows: List<Minute>): List<Thread> {
        if (rows.isEmpty()) return emptyList()
        val keyed = rows.any { it.threadKey.isNotBlank() }
        val bySubject = !keyed && rows.any { it.subject.isNotBlank() }
        val buckets = linkedMapOf<String, MutableList<Minute>>()
        var auto = 0
        var current = ""
        for (row in rows) {
            val key = when {
                keyed && row.threadKey.isNotBlank() -> row.threadKey.trim()
                bySubject && row.subject.isNotBlank() -> "subject:" + row.subject.trim().lowercase()
                row.minuteNo <= 1 || current.isBlank() -> {
                    auto += 1
                    current = "thread-$auto"
                    current
                }
                else -> current
            }
            buckets.getOrPut(key) { mutableListOf() }.add(row.copy(threadKey = key))
        }
        return buckets.map { (key, list) ->
            val ordered = sortMinutes(list)
            val subject = ordered.firstOrNull { it.subject.isNotBlank() }?.subject
                ?: ordered.firstOrNull()?.message?.take(80)
                ?: key
            Thread(key, subject, ordered)
        }
    }

    fun summaryLine(thread: Thread, now: Long): String {
        val turn = thread.nextActor.ifBlank { "nobody" }
        val waited = waitingLabel(now, thread.last?.atMs ?: 0L, thread.last?.at ?: "")
        val resolution = thread.resolution.replace('\n', ' ').take(140)
        return "${thread.subject} · turn: $turn · waited $waited · $resolution"
    }

    fun newReply(
        thread: Thread,
        from: String,
        to: String,
        message: String,
        nextActor: String,
        nextAction: String,
        at: String,
        atMs: Long
    ): Minute {
        val text = message.trim()
        require(text.isNotEmpty()) { "Write a reply first" }
        require(!isClosed(thread.status)) { "This thread is closed" }
        val actor = nextActor.trim().ifBlank { to.trim() }
        val status = if (isOwner(actor)) STATUS_AWAITING else STATUS_OPEN
        return Minute(
            threadKey = thread.key,
            subject = thread.subject,
            minuteNo = nextMinuteNo(thread),
            at = at,
            atMs = atMs,
            from = from.trim().ifBlank { OWNER },
            to = to.trim().ifBlank { actor },
            message = text,
            nextActor = actor,
            nextAction = nextAction.trim().ifBlank { "Reply with a new minute" },
            status = status,
            sourceLink = "",
            implementer = thread.implementer
        )
    }

    fun newClose(
        thread: Thread,
        approved: Boolean,
        note: String,
        implementer: String,
        at: String,
        atMs: Long
    ): Minute {
        require(!isClosed(thread.status)) { "This thread is already closed" }
        val who = implementer.trim()
        if (approved) require(who.isNotEmpty()) { "Name who implements an approved thread" }
        val status = if (approved) STATUS_APPROVED else STATUS_REJECTED
        val resolution = note.trim().ifBlank {
            if (approved) "Approved." else "Rejected."
        }
        return Minute(
            threadKey = thread.key,
            subject = thread.subject,
            minuteNo = nextMinuteNo(thread),
            at = at,
            atMs = atMs,
            from = OWNER,
            to = if (approved) who else thread.last?.from ?: "",
            message = resolution,
            nextActor = if (approved) who else "",
            nextAction = if (approved) "Implement and add a minute with evidence" else "No further action",
            status = status,
            sourceLink = "",
            implementer = if (approved) who else ""
        )
    }

    fun isLegacyInboxHeader(headers: List<String>): Boolean {
        val h = headers.map { it.trim().lowercase() }
        return h.any { it == "inbox id" } && h.any { it == "for ai" }
    }

    fun isMinuteHeader(headers: List<String>): Boolean {
        val h = headers.map { it.trim().lowercase() }
        val hasFrom = h.any { it == "from" }
        val hasTo = h.any { it == "to" }
        val hasMessage = h.any { it.contains("message") || it.contains("response") }
        return hasFrom && hasTo && hasMessage
    }

    fun headerIndex(headers: List<String>, vararg names: String): Int {
        val h = headers.map { it.trim().lowercase() }
        for (name in names) {
            val i = h.indexOf(name.lowercase())
            if (i >= 0) return i
        }
        for (name in names) {
            val i = h.indexOfFirst { it.contains(name.lowercase()) }
            if (i >= 0) return i
        }
        return -1
    }

    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        val s = text.replace("\r\n", "\n").replace('\r', '\n')
        while (i < s.length) {
            val c = s[i]
            when {
                quoted && c == '"' && i + 1 < s.length && s[i + 1] == '"' -> {
                    cell.append('"'); i++
                }
                c == '"' -> quoted = !quoted
                !quoted && c == ',' -> {
                    row.add(cell.toString()); cell.setLength(0)
                }
                !quoted && c == '\n' -> {
                    row.add(cell.toString()); cell.setLength(0)
                    rows.add(row.toList()); row.clear()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            rows.add(row.toList())
        }
        return rows.filter { r -> r.any { it.isNotBlank() } }
    }

    fun minutesFromTable(table: List<List<String>>): Pair<List<Minute>, String> {
        if (table.isEmpty()) return emptyList<Minute>() to "The AI Inbox tab is empty."
        val headerAt = table.indexOfFirst { isLegacyInboxHeader(it) || isMinuteHeader(it) }
        if (headerAt < 0) return emptyList<Minute>() to "The AI Inbox tab has no minute header row yet."
        val headers = table[headerAt]
        if (isLegacyInboxHeader(headers)) {
            return emptyList<Minute>() to
                "The AI Inbox tab is still the original inbox layout. Existing rows are left untouched. Minute threads appear after the minute-sheet layout is in place."
        }
        val iThread = headerIndex(headers, "thread", "thread id", "thread key")
        val iSubject = headerIndex(headers, "subject", "thread subject")
        val iMinute = headerIndex(headers, "minute", "minute number", "minute no")
        val iAt = headerIndex(headers, "date and time", "date/time", "datetime", "date")
        val iFrom = headerIndex(headers, "from")
        val iTo = headerIndex(headers, "to")
        val iMsg = headerIndex(headers, "message or response", "message", "response")
        val iNext = headerIndex(headers, "who must act next", "next actor", "whose turn")
        val iAct = headerIndex(headers, "what they must do", "next action")
        val iStatus = headerIndex(headers, "thread status", "status")
        val iSource = headerIndex(headers, "source record", "source")
        val iImpl = headerIndex(headers, "implementer", "who implements")
        fun cell(row: List<String>, i: Int) = if (i in row.indices) row[i].trim() else ""
        val minutes = table.drop(headerAt + 1).mapIndexedNotNull { idx, row ->
            val message = cell(row, iMsg)
            val from = cell(row, iFrom)
            if (message.isBlank() && from.isBlank()) return@mapIndexedNotNull null
            val at = cell(row, iAt)
            Minute(
                threadKey = cell(row, iThread),
                subject = cell(row, iSubject),
                minuteNo = cell(row, iMinute).filter { it.isDigit() }.toIntOrNull() ?: (idx + 1),
                at = at,
                atMs = parseAt(at),
                from = from,
                to = cell(row, iTo),
                message = message,
                nextActor = cell(row, iNext),
                nextAction = cell(row, iAct),
                status = cell(row, iStatus).ifBlank { STATUS_OPEN },
                sourceLink = cell(row, iSource),
                implementer = cell(row, iImpl)
            )
        }
        return minutes to ""
    }

    fun parseAt(text: String): Long {
        val t = text.trim()
        if (t.isEmpty()) return 0L
        val patterns = listOf(
            "d MMM yyyy, HH:mm",
            "d MMM yyyy HH:mm",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd'T'HH:mm"
        )
        for (p in patterns) {
            try {
                val fmt = java.text.SimpleDateFormat(p, java.util.Locale.UK)
                fmt.timeZone = java.util.TimeZone.getTimeZone("Africa/Dar_es_Salaam")
                val cleaned = t.replace(" EAT", "").replace(" eat", "").trim()
                return fmt.parse(cleaned)?.time ?: continue
            } catch (_: Exception) { }
        }
        return 0L
    }

    fun formatAt(ms: Long): String {
        val fmt = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale.UK)
        fmt.timeZone = java.util.TimeZone.getTimeZone("Africa/Dar_es_Salaam")
        return fmt.format(java.util.Date(ms)) + " EAT"
    }
}
