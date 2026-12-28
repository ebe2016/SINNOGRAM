/*
 * File: MessageLogCheck.kt
 * Purpose: Runs the real MessageLogRules.kt (SIN-A15) with made-up messages, without a phone.
 * What it does: Checks WhatsApp's deleted line, which kept message it belongs to, that nothing is guessed, and the days kept.
 * Run: kotlinc MessageLogRules.kt MessageLogCheck.kt -include-runtime -d x.jar ; java -jar x.jar
 * Created: 2026-12-28 (B10)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val r = MessageLogRules
    listOf("This message was deleted", "\uD83D\uDEAB This message was deleted", "This message was deleted.", "This message was deleted by admin Asha", "Ujumbe huu umefutwa", "You deleted this message").forEach { ok(r.isDeleted(it), "deleted line: $it") }
    listOf("Was this message deleted?", "This message was deleted yesterday by Juma, why?", "Umefuta ujumbe wangu?", "", "deleted").forEach { ok(!r.isDeleted(it), "ordinary message: $it") }
    fun k(id: Long, s: String, t: String, at: Long, del: Long = 0L) = MessageLogRules.Kept(id, s, t, at, del)
    fun l(s: String, t: String, at: Long) = MessageLogRules.Line(s, t, at)
    val gone = "This message was deleted"
    val kept = listOf(k(1, "Juma", "moja", 100), k(2, "Asha", "mbili", 100), k(3, "Juma", "tatu", 300))
    ok(r.match(l("Juma", gone, 100), kept, listOf(l("Juma", gone, 100), l("Juma", "tatu", 300)))?.id == 1L, "same time, right sender")
    ok(r.match(l("Juma", gone, 350), kept, listOf(l("Juma", "moja", 100), l("Juma", gone, 350)))?.id == 3L, "other time: the only one that disappeared")
    ok(r.match(l("Juma", gone, 350), kept, listOf(l("Asha", "mbili", 100), l("Juma", gone, 350))) == null, "two could be it: nothing is guessed")
    ok(r.match(l("Juma", gone, 350), kept, listOf(l("Juma", gone, 350))) == null, "older than the notification shows: nothing is guessed")
    ok(r.match(l("Neema", gone, 100), kept, listOf(l("Neema", gone, 100))) == null, "another person's message is never marked")
    ok(r.match(l("Juma", gone, 100), listOf(k(1, "Juma", "moja", 100, 500)), listOf(l("Juma", gone, 100)))?.deletedAt == 500L, "seen again: already marked")
    ok(r.keepDays(7) == 90 && r.keepDays(365) == 365 && r.cutoff(100 * r.DAY_MS, 30) == 70 * r.DAY_MS, "days")
    println("$good good, $bad bad"); if (bad > 0) System.exit(1)
}
