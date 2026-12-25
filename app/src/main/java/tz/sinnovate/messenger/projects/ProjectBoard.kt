/*
 * File: ProjectBoard.kt
 * Purpose: SIN-A08 – the rules for the Projects, Bell and thread screens (no Android code, no network).
 * What it does: Describes a project, one thread (a row of the project's AI Assignment Log plus its minutes) and decides
 *               which threads need Ismail: to approve, to decide (the AIs disagree or he is named next), to accept
 *               finished work, or because the work is blocked or late. Everything else is routine talk and never rings.
 *               Once Ismail has written the last minute of a thread it is somebody else's turn.
 *               Mirrored by tools/test_projects_a099.py; also run directly with tools/kotlin-checks/ProjectBoardCheck.kt.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-25 (B04): the milestones and assignments of the Project Checklist, with their dates (SIN-A08.06).
 */
package tz.sinnovate.messenger

object ProjectBoard {
    const val OWNER = "Ismail"
    const val SHARED = "ALL"

    enum class Need(val label: String, val group: String) {
        APPROVE("Approve", "Approve"), DECIDE("Decide", "Decide"), ACCEPT("Accept the work", "Accept"),
        BLOCKED("Blocked", "Blocked"), LATE("Late", "Late")
    }

    data class Minute(val no: Int, val at: String, val from: String, val to: String, val text: String,
                      val kind: String, val next: String)

    data class Item(
        val project: String, val id: String, val req: String, val scope: String, val ai: String,
        val capability: String, val why: String, val blockers: String, val criteria: String, val due: String,
        val status: String, val evidence: String, val outcome: String, val reviewer: String, val decision: String,
        val next: String, val approval: String, val receiptStatus: String, val receipt: String,
        val minutes: List<Minute>
    ) {
        val showId: String get() = req.trim().takeIf { r -> r.isNotEmpty() && r.any { it.isDigit() } } ?: id
        val title: String get() = headline(scope.ifBlank { id })
    }

    data class Rule(val id: String, val topic: String, val text: String)

    // One row of the Project Checklist: an assignment under a milestone. Dates are yyyy-MM-dd or empty
    data class Step(val milestone: String, val title: String, val who: String, val start: String, val end: String, val done: Boolean, val note: String) {
        val mine: Boolean get() = !done && who.trim().equals(OWNER, true)
        val dated: Boolean get() = isDate(start) && isDate(end)
        fun ongoing(today: String): Boolean = !done && isDate(start) && start.trim() <= today
    }

    // The days a chart shows: first day, number of days, and today among them
    data class Span(val first: String, val days: Int, val today: Int) {
        fun at(date: String): Int = gap(first, date)
    }

    data class Project(
        val key: String, val name: String, val url: String, val ok: Boolean, val error: String,
        val readAt: Long, val items: List<Item>, val rules: List<Rule> = emptyList(), val steps: List<Step> = emptyList()
    ) { val code: String get() = codeOf(key) }

    data class Board(val projects: List<Project>, val readAt: Long) {
        fun project(key: String): Project? = projects.firstOrNull { it.key == key }
        fun needs(today: String): List<Pair<Item, Need>> =
            projects.flatMap { p -> p.items.mapNotNull { i -> needOf(i, today)?.let { i to it } } }.sortedBy { it.second.ordinal }
        // B05: his own unfinished assignments, and the board after one of them was ticked
        fun mine(): List<Pair<Project, Step>> = projects.flatMap { p -> p.steps.filter { it.mine }.map { p to it } }
        fun ticked(key: String, s: Step): Board = copy(projects = projects.map { p -> if (p.key != key) p else p.copy(steps = p.steps.map { if (it == s) it.copy(done = true) else it }) })
    }

    // Ismail's codes have three letters; longer keys of the directory are shown as they are
    fun codeOf(key: String): String = when (key) {
        "ERMS" -> "ERM"
        "SVT-ERP" -> "SVT"
        else -> key.take(4)
    }

    // The first sentence of the scope, short enough for a list
    fun headline(scope: String): String {
        val s = scope.replace(Regex("^\\s*\\[PROPOSED\\]\\s*", RegexOption.IGNORE_CASE), "").replace(Regex("\\s+"), " ").trim()
        val stop = Regex("[.;:](\\s|$)").find(s, minOf(12, s.length))?.range?.first ?: s.length
        val first = s.substring(0, minOf(stop, s.length))
        if (first.length <= 96) return first
        val cut = first.lastIndexOf(' ', 92).let { if (it < 40) 92 else it }
        return first.substring(0, cut).trimEnd(',', ' ', '-', '–') + "…"
    }

    fun isClosed(i: Item): Boolean {
        val st = i.status.trim().lowercase()
        val ap = i.approval.trim().lowercase()
        if (listOf("closed", "declined", "revoked", "rejected").any { ap.startsWith(it) }) return true
        if (listOf("closed", "cancel", "reject", "withdrawn", "superseded", "deferred").any { st.startsWith(it) }) return true
        return i.minutes.lastOrNull()?.kind in listOf("Accepted", "Closed")
    }

    private val ownerFirst = Regex("^\\W*(ismail|admin(istrator)?)\\b", RegexOption.IGNORE_CASE)
    private val disagree = listOf("propose revision", "recommend reassignment", "decline", "block", "escalate")

    // today = yyyy-MM-dd in East Africa time. null = it does not need Ismail now.
    fun needOf(i: Item, today: String): Need? {
        if (isClosed(i)) return null
        val last = i.minutes.lastOrNull()
        if (last != null && last.from.trim().equals(OWNER, true)) return null
        val st = i.status.trim().lowercase()
        val ap = i.approval.trim().lowercase()
        val cap = i.capability.trim().lowercase()
        return when {
            i.status.isBlank() && i.approval.isBlank() && last == null -> null
            ap.contains("pending") || ap.contains("await") || st.startsWith("awaiting approval") || (ap.isEmpty() && st.startsWith("proposed")) -> Need.APPROVE
            listOf("completed", "done", "released", "verified", "review passed").any { st.startsWith(it) } -> Need.ACCEPT
            st.startsWith("blocked") -> Need.BLOCKED
            isDate(i.due) && i.due.trim() < today -> Need.LATE
            disagree.any { cap.startsWith(it) } -> Need.DECIDE
            last != null && last.next.trim().equals(OWNER, true) -> Need.DECIDE
            ownerFirst.containsMatchIn(i.next) -> Need.DECIDE
            else -> null
        }
    }

    private fun gap(a: String, b: String): Int =
        java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(a.trim()), java.time.LocalDate.parse(b.trim())).toInt()

    fun spanOf(steps: List<Step>, today: String): Span {
        val all = (steps.filter { it.dated }.flatMap { listOf(it.start.trim(), it.end.trim()) } + today).sorted()
        return Span(all.first(), gap(all.first(), all.last()) + 1, gap(all.first(), today))
    }

    // "Everything", "Ongoing" (started, not finished) or "Not finished"; who = "" means everyone
    fun stepsFor(steps: List<Step>, show: String, who: String, today: String): List<Step> = steps.filter { s ->
        (who.isEmpty() || s.who.trim().equals(who, true)) && when (show) {
            "Ongoing" -> s.ongoing(today)
            "Not finished" -> !s.done
            else -> true
        }
    }
    fun peopleOf(steps: List<Step>): List<String> = steps.map { it.who.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    fun percent(steps: List<Step>): Int = if (steps.isEmpty()) 0 else steps.count { it.done } * 100 / steps.size
    fun doneLine(steps: List<Step>): String =
        if (steps.isNotEmpty() && steps.all { it.done }) "All finished" else "${steps.count { it.done }} of ${steps.size} finished"

    fun isDate(s: String): Boolean = Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s.trim())

    // Who has the turn, in plain words
    fun turnOf(i: Item, today: String): String {
        needOf(i, today)?.let {
            return when (it) {
                Need.APPROVE -> "You, to approve"
                Need.ACCEPT -> "You, to accept the work"
                Need.DECIDE -> "You, to decide"
                Need.BLOCKED -> "You: the work is blocked"
                Need.LATE -> "Late since ${i.due.trim()}"
            }
        }
        if (isClosed(i)) return "Closed"
        i.minutes.lastOrNull()?.next?.takeIf { it.isNotBlank() }?.let { return it }
        return i.ai.ifBlank { "Nobody named" }
    }

    fun hasConcern(i: Item, today: String): Boolean =
        !isClosed(i) && (i.blockers.isNotBlank() || needOf(i, today) in listOf(Need.BLOCKED, Need.LATE, Need.DECIDE))

    // A100: the short tag beside a project, and which items are decided in the sheet for now
    fun needTag(n: Int): String = if (n == 1) "1 needs you" else "$n need you"
    fun opensSheet(n: Need, canWrite: Boolean): Boolean = !canWrite && n in listOf(Need.APPROVE, Need.DECIDE, Need.ACCEPT)

    fun needLine(n: Int): String = when (n) {
        0 -> "Nothing needs you now"
        1 -> "1 thing needs you"
        else -> "$n things need you"
    }

    fun agoLine(now: Long, at: Long): String {
        val m = ((now - at) / 60_000L).coerceAtLeast(0)
        return when {
            m < 1 -> "just now"
            m == 1L -> "1 minute ago"
            m < 60 -> "$m minutes ago"
            m < 120 -> "1 hour ago"
            m < 48 * 60 -> "${m / 60} hours ago"
            else -> "${m / (24 * 60)} days ago"
        }
    }

    // The line under a project's name
    fun statusLine(p: Project, today: String, now: Long): String {
        if (!p.ok) return if (p.items.isEmpty()) "Sheet not read. Tap to see why"
            else "Sheet not read since " + agoLine(now, p.readAt)
        val open = p.items.filter { !isClosed(it) }
        val first = open.firstOrNull { needOf(it, today) != null }
        return when {
            first != null -> first.title
            open.isEmpty() -> "Nothing open"
            open.size == 1 -> "1 thread open, with others"
            else -> "${open.size} threads open, with others"
        }
    }

    // A sheet that could not be read this time keeps what was read before, clearly marked as old
    fun merge(old: Board?, new: Board): Board {
        if (old == null) return new
        return new.copy(projects = new.projects.map { p ->
            val before = old.project(p.key)
            if (p.ok || before == null || before.items.isEmpty()) p
            else p.copy(items = before.items, rules = before.rules, steps = p.steps.ifEmpty { before.steps }, readAt = before.readAt)
        })
    }

    // One key per thing that can ring; a new minute or a new reason rings again
    fun ringKey(i: Item, n: Need): String = "${i.project}|${i.id}|${n.name}|${i.minutes.size}"
}
