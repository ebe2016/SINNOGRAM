/*
 * File: GroupShareFormatCheck.kt
 * Purpose: Runs the real GroupShareFormat.kt (IN-186 / IN-188) with made-up names and numbers.
 * What it does: Checks the share text, the em dash, Tanzania +255 normalisation, and that a
 *               missing number is left blank. Fictional data only.
 * Run: kotlinc GroupShareFormat.kt GroupReadParse.kt GroupShareFormatCheck.kt -include-runtime -d x.jar ; java -jar x.jar
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

private var bad = 0
private var good = 0
private fun ok(c: Boolean, s: String) { if (c) good++ else { bad++; println("FAIL: $s") } }

fun main() {
    val f = GroupShareFormat
    ok(f.normalizeNumber("0700000001") == "+255700000001", "local 0-prefix becomes +255")
    ok(f.normalizeNumber("+255 700 000 001") == "+255700000001", "spaced international form")
    ok(f.normalizeNumber("255700000001") == "+255700000001", "255 without plus")
    ok(f.normalizeNumber("700000001") == "+255700000001", "nine-digit Tanzania mobile")
    ok(f.normalizeNumber("") == "" && f.normalizeNumber("Amina Test") == "", "no invented number")
    ok(f.memberLine("Amina Test", "+255700000001") == "Amina Test — +255700000001", "em dash with spaces")
    ok(f.memberLine("Juma Sample", "") == "Juma Sample — ", "missing number stays empty after the dash")
    val text = f.text("Test Group Arusha", listOf(
        f.Member("Amina Test", "0700000001"),
        f.Member("Juma Sample", ""),
        f.Member("Neema Demo", "+255700000003")
    ))
    val lines = text.split("\n")
    ok(lines[0] == "Group: Test Group Arusha", "line 1 is Group: name")
    ok(lines[1] == "Amina Test — +255700000001", "first member line")
    ok(lines[2] == "Juma Sample — ", "member without a number")
    ok(lines[3] == "Neema Demo — +255700000003", "third member line")
    ok(!text.contains("Read a WhatsApp group"), "old label is not in the share text")

    val snap = GroupReadParse.snapshot(
        listOf("Test Group Arusha"),
        listOf(
            GroupReadParse.Row("Amina Test", "+255 700 000 001"),
            GroupReadParse.Row("+255 700 000 002", ""),
            GroupReadParse.Row("Add members", ""),
            GroupReadParse.Row("You", "")
        ),
        "Group info 3 participants",
        ""
    )
    ok(snap.groupInfo && snap.groupName == "Test Group Arusha", "group name from Group info")
    ok(snap.members.size == 2, "buttons and You are not members")
    ok(snap.members[0].number == "+255700000001", "saved name keeps the visible number")
    ok(snap.members[1].name.contains("700000002") && snap.members[1].number == "+255700000002", "unsaved row that is a number")

    if (bad > 0) {
        println("$bad failed, $good passed")
        kotlin.system.exitProcess(1)
    }
    println("group share format ok ($good)")
}
