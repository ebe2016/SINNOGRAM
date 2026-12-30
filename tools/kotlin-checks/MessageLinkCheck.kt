/*
 * File: MessageLinkCheck.kt
 * Purpose: Runs the real MessageLinkRules.kt (SIN-A30) without a phone.
 * What it does: Checks which links are taken and which are refused, the number, the hidden signs, the length, and what counts as sent.
 *               Links are packed by the app's own SvtLink.pack. Made-up numbers only.
 * Run: kotlinc GroupShareFormat.kt SvtLink.kt MessageLinkRules.kt MessageLinkCheck.kt -include-runtime -d x.jar ; java -jar x.jar
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val r = MessageLinkRules
    fun link(body: String) = "sinnogram://send-message?m=" + SvtLink.pack(body)
    val words = "Habari Asha,\nada ya BRELA: TSh 95,000 😀\nKumb. 99000000001"
    for (n in listOf("+255700000001", "0700 000 001", "255700000001", "700000001")) {
        val p = r.parse(link("To: $n\n$words"))
        ok(p.error == "" && p.number == "+255700000001" && p.text == words, "taken: $n")
    }
    ok(r.parse(link("To: 0700000001\r\n$words")).text == words, "lines of Windows")
    ok(r.parse(link("To: +15550000001\nHi")).number == "+15550000001", "another country")
    // refused, and then neither a number nor words come out
    for ((s, why) in listOf(null to "nothing", "" to "empty", "sinnogram://send-message" to "no message", "sinnogram://send-message?m=" to "empty message",
        "sinnogram://group-info?m=" + SvtLink.pack("To: 0700000001\nHi") to "another door", "https://example.org/?m=" + SvtLink.pack("To: 0700000001\nHi") to "a web address",
        link("To: 0700000001\nHi") + "&send=1" to "something added", link("To: 0700000001\nHi") + "#x" to "something after #", "sinnogram://send-message?m=%%%" to "wrong signs", "sinnogram://send-message?m=_____w" to "not words",
        "sinnogram://send-message?m=A" to "a wrong length", link("$words") to "no To", link("To: Asha\nHi") to "a name for a number", link("To: \nHi") to "no number",
        link("To: 0700000001, 0700000002\nHi") to "two numbers", link("To: 0700000001x\nHi") to "a letter in the number", link("To: 12345\nHi") to "too short", link("To: +2557000\nHi") to "a short Tanzanian number",
        link("To: +2557000000012\nHi") to "a long Tanzanian number", link("To: +0700000001\nHi") to "+0", link("To: +1234567890123456\nHi") to "too long a number", link("To: 0700000001") to "no words", link("To: 0700000001\n \n\u200B\n") to "only empty signs",
        link("To: 0700000001\n" + "a".repeat(1501)) to "1501 characters", "sinnogram://send-message?m=" + "A".repeat(12_000) to "a link that is too long")) {
        val p = r.parse(s); ok(p.error.isNotEmpty() && p.number == "" && p.text == "", "refused: $why")
    }
    ok(r.parse(link("To: 0700000001\n" + "a".repeat(1500))).text.length == 1500, "1500 characters go")
    // what is seen is what goes
    ok(r.clean("Lipa\u202E 000,59\u202C kwa\u200B leo\u0007") == "Lipa 000,59 kwa leo", "hidden signs are taken out")
    ok(r.clean("a" + "\n".repeat(80) + "b") == "a\n\nb", "words cannot hide far below")
    ok(r.clean("👨\u200D👩\u200D👧 *Sawa*") == "👨\u200D👩\u200D👧 *Sawa*", "a family sign and bold stay")
    ok(r.show("+255700000001") == "+255 700 000 001", "easy to read")
    // sent, not sent, not certain
    val S = MessageLinkRules.Verdict.SENT; val N = MessageLinkRules.Verdict.NOT_SENT; val U = MessageLinkRules.Verdict.UNSURE
    ok(r.verdict(true, "", words, words) == S && r.verdict(true, "", null, words) == S, "pressed, the box is empty")
    ok(r.verdict(true, words, null, words) == N, "pressed, but the words still stand in the box")
    ok(r.verdict(true, null, null, words) == U && r.verdict(true, null, "other words", words) == U, "pressed, WhatsApp cannot be seen")
    ok(r.verdict(true, null, words, words) == S, "seen in the chat")
    ok(r.verdict(false, null, null, words) == N && r.verdict(false, "", "other words", words) == N, "never pressed")
    ok(r.verdict(false, words, words, words) == N, "typed, not pressed")
    ok(r.verdict(false, "", words, words) == U, "not pressed, but the same words stand in the chat")
    ok(r.verdict(true, "", "Sawa", "*Sawa*") == S, "bold signs")
    println("message link rules: $good passed, $bad failed")
    if (bad > 0) kotlin.system.exitProcess(1)
}
