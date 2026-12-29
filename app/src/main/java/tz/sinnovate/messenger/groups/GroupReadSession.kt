/*
 * File: GroupReadSession.kt
 * Purpose: IN-186 / IN-188 – the in-memory list for one WhatsApp group info share.
 * What it does: Holds the group name and members only while the user is in the WhatsApp group info
 *               flow. Nothing is written to Prefs, files, the activity log or a server. Cleared when
 *               the screen closes. Reading of WhatsApp is allowed only after the consent tap of
 *               this visit.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

object GroupReadSession {

    @Volatile var consented = false
        private set
    @Volatile var reading = false
        private set

    var groupName: String = ""
    val members: MutableList<GroupShareFormat.Member> = mutableListOf()
    var status: String = ""

    fun beginVisit() {
        GroupReadBar.reset()
        consented = false
        reading = false
        groupName = ""
        members.clear()
        status = ""
    }

    fun agree() {
        consented = true
        reading = true
        status = "Open WhatsApp, open the group, then tap the group name to open Group info."
    }

    // B16: WhatsApp is opened again after Stop
    fun resumeReading() {
        if (consented) reading = true
        GroupReadBar.reset()
    }

    fun stopReading() {
        reading = false
        GroupReadBar.hide()
    }

    fun clear() {
        GroupReadBar.reset()
        consented = false
        reading = false
        groupName = ""
        members.clear()
        status = ""
    }

    fun putMember(m: GroupShareFormat.Member) {
        val name = m.name.trim()
        if (name.isEmpty()) return
        val number = GroupShareFormat.normalizeNumber(m.number).ifBlank { m.number.trim() }
        val idx = members.indexOfFirst {
            (number.isNotEmpty() && GroupShareFormat.normalizeNumber(it.number) == number) ||
                (number.isEmpty() && it.name.equals(name, ignoreCase = true) && it.number.isBlank())
        }
        val row = GroupShareFormat.Member(name, number)
        if (idx >= 0) members[idx] = row else members.add(row)
    }

    fun replaceAll(group: String, list: List<GroupShareFormat.Member>) {
        if (group.isNotBlank()) groupName = group.trim()
        for (m in list) putMember(m)
    }
}
