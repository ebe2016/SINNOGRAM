/*
 * File: NoteRulesCheck.kt
 * Purpose: Runs the real NoteRules.kt (SIN-A18) with made-up notes, without a phone.
 * What it does: Checks titles, checklists, search, the message for the sheet, the steady client id, and where a note stands.
 * Run: kotlinc NoteRules.kt NoteRulesCheck.kt -include-runtime -d x.jar ; java -jar x.jar
 * Created: 2026-12-28 (B11)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val r = NoteRules
    val n = NoteRules.Note(7, "Kitufe kipya\nNiweze kushiriki noti", "SIN", "Ideas", "Claude")
    ok(r.title(n) == "Kitufe kipya", "the first line is the title")
    ok(r.title(n.copy(text = "\n ☐ Kwanza")) == "Kwanza", "a title without its box")
    ok(r.title(n.copy(text = "")) == "Empty note" && r.title(n.copy(text = "", pics = listOf("a"))) == "Picture", "a note without words")
    ok(r.title(n.copy(text = "neno ".repeat(40))).length <= 81, "a long title is cut")
    // checklist
    ok(r.addBox("", 0) == ("☐ " to 2), "a box in an empty note")
    ok(r.addBox("Ajenda", 6) == ("Ajenda\n☐ " to 9), "the title stays, the box goes under it")
    ok(r.addBox("Ajenda\nwatu", 11) == ("Ajenda\n☐ watu" to 13), "a line becomes a box")
    ok(r.addBox("☐ moja", 6) == ("☐ moja\n☐ " to 9), "the next box")
    ok(r.addBox("Ajenda\n", 7) == ("Ajenda\n☐ " to 9), "an empty line becomes a box")
    ok(r.addBox("abc", 99).first == "abc\n☐ ", "a cursor outside the words does not break it")
    ok(r.tick("a\n☐ b", 1) == "a\n☑ b" && r.tick("a\n☑ b", 1) == "a\n☐ b" && r.tick("a\n☐ b", 0) == "a\n☐ b", "ticks")
    // search
    val all = listOf(n, n.copy(id = 8, text = "Malipo", book = "SVT-ERP", who = "Grok"))
    val name = { k: String -> if (k == "SIN") "SINNOGRAM" else "SVT app" }
    ok(r.find(all, "sinnogram kitufe", name).size == 1 && r.find(all, "GROK", name).size == 1 && r.find(all, "kitufe malipo", name).isEmpty() && r.find(all, "  ", name).isEmpty(), "search")
    // sending
    ok(n.canSend && !n.copy(who = "").canSend && !n.copy(book = NoteRules.MINE).canSend && !n.copy(book = "").canSend && !n.copy(thread = "SIN-MIN-001").canSend && !n.copy(text = " ").canSend, "what can be sent")
    ok(r.message(n).startsWith("Kitufe kipya\nNiweze") && r.message(n).endsWith("[SINNONOTE, Ideas.]"), "the message")
    ok("2 pictures stay on Ismail's phone" in r.message(n.copy(pics = listOf("a", "b"))), "pictures are named, not sent")
    ok(r.tooLong(n) == 0 && r.tooLong(n.copy(text = "a".repeat(4000))) > 0, "too long")
    ok(r.clientId(n) == r.clientId(n.copy(changed = 5)) && r.clientId(n) != r.clientId(n.copy(text = "x")) && r.clientId(n) != r.clientId(n.copy(who = "Grok")), "the client id follows the words")
    ok(Regex("^[A-Za-z0-9-]{8,64}$").matches(r.clientId(n)), "the client id is one the script takes")
    // where it stands
    val s = n.copy(thread = "SIN-MIN-001")
    ok(r.state(n, emptyList(), false, "Ismail") == NoteRules.State.HERE, "here")
    ok(r.state(s, listOf("Ismail"), false, "Ismail") == NoteRules.State.SENT, "sent")
    ok(r.state(s, listOf("Ismail", "Claude"), false, "Ismail") == NoteRules.State.ANSWERED, "answered")
    ok(r.state(s, listOf("Ismail"), true, "Ismail") == NoteRules.State.FINISHED && r.state(n.copy(done = true), emptyList(), false, "Ismail") == NoteRules.State.FINISHED, "finished")
    println("$good good, $bad bad")
    if (bad > 0) kotlin.system.exitProcess(1)
}
