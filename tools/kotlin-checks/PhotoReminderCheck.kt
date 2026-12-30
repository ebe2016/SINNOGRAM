/*
 * File: PhotoReminderCheck.kt
 * Purpose: Runs the real PhotoReminderRules.kt (SIN-A28) without a phone.
 * What it does: Checks when the next reminder comes, photos that arrive together, which sound fits, the words of the voice, the list of
 *               waiting chats, and what may be opened in a chat.
 * Run: kotlinc PhotoReminderRules.kt PhotoReminderCheck.kt -include-runtime -d x.jar ; java -jar x.jar
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val r = PhotoReminderRules
    val h = 60; val seven = 7 * h; val ten = 22 * h
    // every hour inside the day
    ok(r.nextIn(10 * h, 0, 60, emptyList(), seven, ten) == 60, "an hour after the last one")
    ok(r.nextIn(10 * h, 45, 60, emptyList(), seven, ten) == 15, "the rest of the hour")
    ok(r.nextIn(10 * h, 500, 60, emptyList(), seven, ten) == 1, "long overdue: at once")
    ok(r.nextIn(21 * h, 0, 60, emptyList(), seven, ten) == 60, "22:00 itself still rings")
    ok(r.nextIn(21 * h + 30, 0, 60, emptyList(), seven, ten) == 9 * h + 30, "after 22:00: 07:00 the next morning")
    ok(r.nextIn(23 * h, 500, 60, emptyList(), seven, ten) == 8 * h, "at night: 07:00")
    ok(r.nextIn(3 * h, 0, 180, emptyList(), seven, ten) == 4 * h, "03:00: 07:00")
    ok(r.nextIn(23 * h, 0, 60, emptyList(), seven, seven) == 60, "from = until: the whole day")
    // chosen times
    val t = r.parseTimes("17:00, 10:00,13:00,25:00,x")
    ok(t == listOf(600, 780, 1020) && r.timesText(t) == "10:00,13:00,17:00", "times are read and written")
    ok(r.nextIn(11 * h, 0, 60, t, seven, ten) == 120, "the next chosen time")
    ok(r.nextIn(18 * h, 0, 60, t, seven, ten) == 16 * h, "the first one tomorrow")
    ok(r.nextIn(10 * h, 0, 60, t, seven, ten) == 180, "the time that has just rung does not ring again")
    ok(r.nextIn(10 * h, 0, 60, listOf(600), seven, ten) == 24 * h, "one time a day")
    // a window over midnight
    ok(r.inWindow(23 * h, 20 * h, 2 * h) && r.inWindow(1 * h, 20 * h, 2 * h) && !r.inWindow(12 * h, 20 * h, 2 * h), "over midnight")
    // photos together
    ok(!r.ringsOnArrival(119_000, 1) && r.ringsOnArrival(120_001, 1) && r.ringsOnArrival(5, 1_000_000), "one sound within two minutes; a clock set back does not silence it")
    ok(r.repeats(true, 2, true) && !r.repeats(true, 3, true) && !r.repeats(false, 0, true) && !r.repeats(true, 0, false), "the extra repeat")
    // sounds
    fun s(locked: Boolean, silent: Boolean = false, even: Boolean = false, quiet: Boolean = false, call: Boolean = false) = r.sound(locked, "both", "deep", silent, even, quiet, call)
    ok(s(true) == r.let { PhotoReminderRules.Sound.BEEP_VOICE } && s(false) == PhotoReminderRules.Sound.DEEP, "locked: beep and voice; open: deep")
    ok(s(true, silent = true) == PhotoReminderRules.Sound.NONE && s(true, silent = true, even = true) == PhotoReminderRules.Sound.BEEP_VOICE, "phone on silent")
    ok(s(true, even = true, quiet = true) == PhotoReminderRules.Sound.NONE && s(false, call = true) == PhotoReminderRules.Sound.NONE, "never at night or in a call")
    // voice
    ok(r.say(3, true) == "Kuna picha tatu za wateja zinasubiri. Tafadhali fungua simu.", "the words of the drawing")
    ok(r.say(1, true).startsWith("Kuna picha moja ya mteja") && r.say(12, true).contains("picha 12 za") && r.say(1, false).startsWith("One") && r.say(3, false).startsWith("3 customer photos are"), "one, many, English")
    // the list
    val a = PhotoReminderRules.Item("k", "Asha", "com.whatsapp", false, 100, 2, 1)
    ok(r.isNew(emptyList(), "k", 100) && !r.isNew(listOf(a), "k", 100) && r.isNew(listOf(a), "k", 101), "the same photo rings once")
    val b = r.add(listOf(a), a.copy(time = 100, count = 1, tries = 0))
    ok(b.size == 1 && b[0].count == 2 && b[0].tries == 1, "seen again: nothing is lost")
    ok(r.add(listOf(a), a.copy(time = 200, count = 3)).single().let { it.count == 3 && it.tries == 0 } && r.total(r.add(listOf(a), a.copy(key = "z", count = 1))) == 3, "a new photo starts again; the sum")
    // what may be opened
    ok(r.mayOpen(listOf("com.whatsapp:id/image"), listOf("Photo", "10:22")), "a photo")
    ok(!r.mayOpen(listOf("com.whatsapp:id/view_once_media_container"), listOf("Photo")) && !r.mayOpen(listOf("x:id/image"), listOf("View once photo")), "never a view-once photo")
    ok(!r.mayOpen(listOf("x:id/image"), listOf("Play video")) && !r.mayOpen(listOf("x:id/sticker_image"), emptyList()), "no video, no sticker")
    ok(r.isDownload("control_btn", "Download", "") && r.isDownload("", "", "245 kB") && r.isDownload("", "", "1.2 MB") && r.isDownload("", "Pakua picha", ""), "the download button")
    ok(!r.isDownload("", "Cancel download", "") && !r.isDownload("", "", "2 MB for you?") && !r.isDownload("image", "Photo", "10:22"), "not the download button")
    println("photo reminder rules: $good passed, $bad failed")
    if (bad > 0) kotlin.system.exitProcess(1)
}
