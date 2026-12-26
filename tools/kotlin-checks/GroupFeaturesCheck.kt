/*
 * File: GroupFeaturesCheck.kt
 * Purpose: Runs the real GroupFeatures.kt (SIN-A11, SIN-A10) with made-up data, without a phone.
 * What it does: Checks picking groups, the choice for each group, one copy of each message, taking private details out,
 *               that only approved answers reach the AI, and WhatsApp's words for a muted chat.
 * Run: kotlinc GroupFeatures.kt GroupFeaturesCheck.kt -cp <org.json> -include-runtime -d x.jar ; java -cp x.jar:<org.json> tz.sinnovate.messenger.GroupFeaturesCheckKt
 * Created: 2026-12-26 (B06)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val f = GroupFeatures
    ok(f.nameKey("Mfano Tax Group (3 messages)") == "mfano tax group", "message count is not part of the name")
    ok(f.nameKey("Mfano  (Dar)") == "mfano (dar)", "other brackets stay")
    var p = f.pick(emptyList(), "com.whatsapp|1@g.us", "Mfano Tax Group", true)
    ok(f.picked(f.parsePicks(f.picksJson(p)), "com.whatsapp|1@g.us", "Renamed"), "found by its key after a rename")
    ok(f.picked(p, "", "MFANO tax group"), "found by its name")
    ok(!f.picked(p, "com.whatsapp|2@g.us", "Mfano Family") && !f.picked(listOf(GroupFeatures.Pick("", "")), "", ""), "another group is not picked")
    p = f.pick(p, "", "Mfano Tax Group", false); ok(p.isEmpty(), "unticked")

    val m = f.parseModes(f.modesJson(mapOf("a" to "ask", "b" to "auto", "c" to "nonsense")))
    ok(m == mapOf("a" to "ask", "b" to "auto"), "only known choices are read")
    ok(f.parseModes("broken").isEmpty() && f.parseTimes("").isEmpty(), "broken data is empty, never a permission")

    val id = f.messageId("Mfano", "Asha", "Habari", 1_000_000_020_000L)
    ok(id == f.messageId("mfano (2 messages)", "asha ", "Habari ", 1_000_000_040_000L - 1), "the same message in the same minute has one id")
    ok(id != f.messageId("Mfano", "Juma", "Habari", 1_000_000_020_000L), "another sender is another message")

    val h = f.hidePrivate("Asha Mfano: call +255 700 000 000 or 0700000000, a@b.co.tz, on 20-12-2026, fee 150,000, asha mfano", listOf("Asha Mfano", "~Juma", "You"))
    ok("Asha" !in h && "700" !in h && "@" !in h, "name, numbers and e-mail are out: $h")
    ok("20-12-2026" in h && "150,000" in h, "dates and prices stay: $h")
    ok(f.hidePrivate("Ashantis", listOf("Asha")) == "Ashantis", "only whole names")

    val found = f.parseFound("{\"items\":[{\"q\":\"When is VAT due?\",\"a\":\"The 20th.\",\"asked\":3},{\"q\":\"\",\"a\":\"x\"},{\"q\":\"Who is Asha?\",\"a\":\"Asha is 0700000000\"}]}", listOf("Asha"))
    ok(found.size == 2 && found[1].first == "Who is a member?" && "0700" !in found[1].second, "empty ones out, private details out of the answer too")
    ok(f.parseFound("no json", emptyList()).isEmpty(), "a bad answer gives nothing")
    var l = f.merge(emptyList(), found, "Mfano", 5L)
    ok(l.all { it.state == GroupFeatures.NEW } && f.forAi(l) == "", "nothing reaches the AI before Use it")
    l = f.setState(l, l[0].id, GroupFeatures.USED)
    ok("The 20th." in f.forAi(l) && "member" !in f.forAi(l), "only the approved one reaches the AI")
    l = f.merge(l, listOf(Triple("when is VAT due", "The 25th.", 2)), "Mfano", 9L)
    ok(l.size == 2 && l[0].asked == 5 && l[0].answer == "The 20th." && l[0].state == GroupFeatures.USED, "a known question counts up; its approved answer never changes")
    ok(f.parseLearned(f.learnedJson(l)) == l, "saved and read back the same")
    val many = f.merge(l, (1..500).map { Triple("Question number $it?", "Answer $it", 1) }, "Mfano", 10L, max = 50)
    ok(many.size == 50 && many.any { it.id == l[0].id }, "never too many, and an approved one is never dropped")
    ok(f.forAi((1..500).map { GroupFeatures.Learned("$it", "Question $it?", "A".repeat(200), "G", 1, "used", it.toLong()) }).length <= 8_000, "short enough for the AI")

    ok(f.isMuteSign("mute_indicator", "") && f.isMuteSign("", "muted"), "the crossed-out bell")
    ok(!f.isMuteSign("single_msg_tv", "please unmute me") && !f.isMuteSign("unmute", ""), "a message about muting is not a sign")
    ok(f.isUnmuteButton("unmute notifications") && !f.isUnmuteButton("mute notifications") && !f.isUnmuteButton("delete chat") && !f.isUnmuteButton("unmute me please"), "only Unmute is ever tapped")
    ok(f.isHeldSign("", "delete chat") && !f.isHeldSign("", "archived") && !f.isHeldSign("", "chats"), "Back only while a row is held")
    println("GroupFeatures: $good passed, $bad failed")
    if (bad > 0) kotlin.system.exitProcess(1)
}
