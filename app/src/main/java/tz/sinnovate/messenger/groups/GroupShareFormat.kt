/*
 * File: GroupShareFormat.kt
 * Purpose: IN-186 / IN-188 – the exact share text for WhatsApp group info.
 * What it does: Turns a group name and a list of members into the plain text SVT parses:
 *               line 1 is "Group: <group name>", then one member per line as
 *               "<Name> — <WhatsApp number>" (em dash with spaces). Local Tanzanian
 *               numbers that start with 0 become +255…. A member with no resolvable
 *               number is written as "<Name> — " with nothing after the dash.
 *               Pure Kotlin, no Android calls. Mirrored in tools/test_in186_group_info.py
 *               and tools/kotlin-checks/GroupShareFormatCheck.kt.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

object GroupShareFormat {

    const val EM_DASH = "\u2014"
    const val SEP = " $EM_DASH "

    data class Member(val name: String, val number: String)

    // Local 0-prefixed Tanzania numbers become +255…; already-international numbers keep +.
    // Returns "" when the text is not a phone number, so a missing number is never invented.
    fun normalizeNumber(raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return ""
        val d = s.filter { it.isDigit() }
        if (d.length < 7) return ""
        return when {
            d.length == 10 && d.startsWith("0") -> "+255" + d.substring(1)
            d.length == 12 && d.startsWith("255") -> "+$d"
            d.length == 9 && (d.startsWith("6") || d.startsWith("7")) -> "+255$d"
            s.startsWith("+") && d.length in 8..15 -> "+$d"
            d.length in 8..15 && !s.any { it.isLetter() } -> "+$d"
            else -> ""
        }
    }

    fun looksLikeNumber(raw: String?): Boolean {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty()) return false
        if (!s.all { it.isDigit() || it in "+ -().\u00A0\u202A\u202C" }) return false
        return s.count { it.isDigit() } >= 7
    }

    fun memberLine(name: String, number: String?): String {
        val n = name.trim().ifBlank { "Unknown" }
        val num = normalizeNumber(number)
        return n + SEP + num
    }

    // Line 1: Group: <name>
    // Then one member per line: <Name> — <number or empty>
    fun text(groupName: String, members: List<Member>): String {
        val title = groupName.trim().ifBlank { "Untitled group" }
        val lines = ArrayList<String>(members.size + 1)
        lines.add("Group: $title")
        for (m in members) lines.add(memberLine(m.name, m.number))
        return lines.joinToString("\n")
    }
}
