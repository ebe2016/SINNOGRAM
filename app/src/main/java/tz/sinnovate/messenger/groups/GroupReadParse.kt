/*
 * File: GroupReadParse.kt
 * Purpose: IN-186 / IN-188 – turn the visible WhatsApp Group info rows into a group name and members.
 * What it does: Pure rules (no Android calls) that decide whether a screen looks like Group info,
 *               pick the group name, keep participant rows, skip buttons such as Add members,
 *               and treat a row as a number when WhatsApp shows digits instead of a saved name.
 *               Mirrored in tools/test_in186_group_info.py.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

object GroupReadParse {

    data class Row(val name: String, val detail: String = "")
    data class Snapshot(val groupName: String, val members: List<GroupShareFormat.Member>, val groupInfo: Boolean)

    private val GROUP_INFO_MARKS = listOf(
        "group info", "info ya kikundi", "taarifa za kikundi",
        "participants", "washiriki", "members",
        "add members", "ongeza washiriki", "invite to group via link"
    )

    private val SKIP = listOf(
        "add members", "add participant", "ongeza washiriki", "invite to group via link",
        "invite via link", "group info", "info ya kikundi", "media, links, and docs",
        "media, links and docs", "mute notifications", "custom notifications",
        "encryption", "disappearing messages", "chat lock", "starred messages",
        "wallpaper", "export chat", "clear chat", "exit group", "report group",
        "leave group", "you", "group admin", "admin", "view all", "see all",
        "search", "audio", "video", "call", "message", "share", "edit",
        "created by", "created on"
    )

    fun looksLikeGroupInfo(words: String): Boolean {
        val w = words.lowercase()
        return GROUP_INFO_MARKS.any { w.contains(it) }
    }

    fun cleanName(raw: String): String =
        raw.trim().removePrefix("~").trim()

    fun skipLabel(raw: String): Boolean {
        val t = cleanName(raw).lowercase()
        if (t.isEmpty()) return true
        if (t in SKIP) return true
        if (SKIP.any { t == it || t.startsWith("$it ") }) return true
        if (Regex("^\\d+\\s+(participants|members|washiriki)$").matches(t)) return true
        if (t.startsWith("view all") || t.startsWith("see all")) return true
        return false
    }

    fun pickGroupName(candidates: List<String>, fallback: String = ""): String {
        for (c in candidates) {
            val t = cleanName(c)
            if (t.isEmpty() || skipLabel(t) || GroupShareFormat.looksLikeNumber(t)) continue
            if (t.length in 1..120) return t
        }
        return fallback.trim()
    }

    fun memberFromRow(row: Row): GroupShareFormat.Member? {
        val nameRaw = cleanName(row.name)
        val detail = row.detail.trim()
        if (nameRaw.isEmpty() && detail.isEmpty()) return null
        if (skipLabel(nameRaw) && !GroupShareFormat.looksLikeNumber(nameRaw)) return null
        val nameIsNumber = GroupShareFormat.looksLikeNumber(nameRaw)
        val detailIsNumber = GroupShareFormat.looksLikeNumber(detail)
        val number = when {
            detailIsNumber -> GroupShareFormat.normalizeNumber(detail)
            nameIsNumber -> GroupShareFormat.normalizeNumber(nameRaw)
            else -> ""
        }
        val name = when {
            nameRaw.isNotEmpty() && !nameIsNumber -> nameRaw
            detail.isNotEmpty() && !detailIsNumber && !skipLabel(detail) -> cleanName(detail)
            nameIsNumber -> nameRaw
            else -> nameRaw.ifBlank { detail }
        }
        if (name.isBlank()) return null
        if (skipLabel(name) && number.isEmpty()) return null
        return GroupShareFormat.Member(name, number)
    }

    fun snapshot(groupCandidates: List<String>, rows: List<Row>, words: String, fallbackName: String = ""): Snapshot {
        val info = looksLikeGroupInfo(words) || rows.isNotEmpty()
        val group = pickGroupName(groupCandidates, fallbackName)
        val seen = LinkedHashMap<String, GroupShareFormat.Member>()
        for (row in rows) {
            val m = memberFromRow(row) ?: continue
            val key = if (m.number.isNotEmpty()) "n:" + m.number else "a:" + m.name.lowercase()
            if (key !in seen) seen[key] = m
        }
        return Snapshot(group, seen.values.toList(), info)
    }
}
