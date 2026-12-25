/*
 * File: tools/kotlin-checks/ProjectBoardCheck.kt
 * Purpose: SIN-A08 – runs the real ProjectBoard.kt rules (not a mirror) on made-up threads.
 * What it does: kotlinc ProjectBoard.kt ProjectBoardCheck.kt -include-runtime -d check.jar, then java -jar check.jar. Not part of the app.
 * Created: 2026-12-24 (A099)
 */
package tz.sinnovate.messenger

import tz.sinnovate.messenger.ProjectBoard.Need

fun main() {
    var bad = 0
    fun ok(c: Boolean, m: String) { println((if (c) "PASS " else "FAIL ") + m); if (!c) bad++ }
    fun i(st: String, ap: String, next: String = "", due: String = "", cap: String = "", ms: List<ProjectBoard.Minute> = emptyList(), id: String = "A-1") =
        ProjectBoard.Item("ERMS", id, "", "Take the key out. More.", "Claude", cap, "", "", "", due, st, "", "", "", "", next, ap, "", "", ms)
    val me = ProjectBoard.Minute(1, "", "Ismail", "Claude", "Yes", "Approved", "Claude")
    val ai = ProjectBoard.Minute(2, "", "Claude", "Ismail", "Question", "Answer", "Ismail")
    val t = "2026-12-24"
    listOf(i("Proposed", "Pending approval") to Need.APPROVE, i("Proposed", "Scope approved") to null, i("Proposed", "Pending approval", ms = listOf(me)) to null,
        i("Proposed", "Scope approved", ms = listOf(me, ai)) to Need.DECIDE, i("Completed", "Scope approved") to Need.ACCEPT, i("Completed", "Closed approved") to null,
        i("Blocked", "Scope approved") to Need.BLOCKED, i("In progress", "Scope approved", due = "2026-12-23") to Need.LATE, i("In progress", "Scope approved", due = "2026-12-24") to null,
        i("In progress", "Scope approved", cap = "Propose revision") to Need.DECIDE, i("Proposed", "Scope approved", next = "Ismail connects it") to Need.DECIDE,
        i("Proposed", "Scope approved", next = "ChatGPT reviews. Then: Ismail approves") to null, i("Closed", "Scope approved") to null, i("Proposed", "Declined") to null, i("", "") to null
    ).forEachIndexed { n, (x, want) -> ok(ProjectBoard.needOf(x, t) == want, "case $n: ${ProjectBoard.needOf(x, t)}") }
    ok(ProjectBoard.headline("[PROPOSED] Take the key out. More words.") == "Take the key out", "headline")
    ok(ProjectBoard.headline("x".repeat(300)).length <= 97, "headline of one very long word")
    ok(ProjectBoard.headline("") == "" && ProjectBoard.headline("Short") == "Short", "short and empty headline")
    fun p(ok: Boolean, items: List<ProjectBoard.Item>, at: Long) = ProjectBoard.Project("ERMS", "E", "", ok, "", at, items)
    val old = ProjectBoard.Board(listOf(p(true, listOf(i("Proposed", "Pending approval")), 1000)), 1000)
    val m = ProjectBoard.merge(old, ProjectBoard.Board(listOf(p(false, emptyList(), 9000)), 9000)).projects[0]
    ok(m.items.size == 1 && !m.ok && m.readAt == 1000L, "a sheet that was not read keeps its old lines and its old time")
    ok(ProjectBoard.statusLine(p(false, emptyList(), 0), t, 0).startsWith("Sheet not read"), "never silent about a sheet that was not read")
    fun s(who: String, done: Boolean, a: String = "", b: String = "") = ProjectBoard.Step("M", "T", who, a, b, done, "")
    val steps = listOf(s("Claude", true, "2026-12-23", "2026-12-24"), s("Ismail", false), s("Grok", false, "2026-12-27", "2027-01-02"))
    ok(ProjectBoard.spanOf(steps, "2026-12-25") == ProjectBoard.Span("2026-12-23", 11, 2) && ProjectBoard.spanOf(steps, "2026-12-25").at("2027-01-02") == 10, "the chart runs from the first to the last day, over New Year")
    ok(ProjectBoard.spanOf(emptyList(), t) == ProjectBoard.Span(t, 1, 0), "no dates: the chart shows today")
    ok(ProjectBoard.stepsFor(steps, "Not finished", "", t).size == 2 && ProjectBoard.stepsFor(steps, "Everything", "", t).size == 3 && ProjectBoard.stepsFor(steps, "Everything", "Grok", t).size == 1, "the buttons, and who does the work")
    ok(ProjectBoard.stepsFor(steps, "Ongoing", "", "2026-12-26").isEmpty() && ProjectBoard.stepsFor(steps, "Ongoing", "", "2026-12-27").size == 1, "ongoing begins on its first day")
    ok(ProjectBoard.percent(steps) == 33 && ProjectBoard.doneLine(steps) == "1 of 3 finished" && ProjectBoard.doneLine(steps.take(1)) == "All finished", "how much is finished")
    val bd = ProjectBoard.Board(listOf(ProjectBoard.Project("X", "X", "", true, "", 0, emptyList(), emptyList(), steps)), 0)
    ok(bd.mine().size == 1 && bd.ticked("X", steps[1]).mine().isEmpty() && bd.ticked("Y", steps[1]).mine().size == 1 && bd.ticked("X", steps[1]).projects[0].steps[0] == steps[0], "a tick finishes his own row and no other")
    if (bad > 0) { println("$bad failed"); kotlin.system.exitProcess(1) }
}
