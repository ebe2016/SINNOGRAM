/*
 * File: GroupMemberReader.kt
 * Purpose: IN-186 / IN-188 – read the open WhatsApp Group info screen through Accessibility.
 * What it does: Only while the user has agreed on this visit, and only for com.whatsapp and
 *               com.whatsapp.w4b, reads the visible group name and participant rows, taps
 *               "View all" when it is there, and scrolls the list. Does not send anything.
 *               Stops when the user leaves the flow. WhatsApp has no public members API, so
 *               this is a best-effort read of what is on screen.
 *               B16 (SIN-A19.01): it reads only the Group info screen. The chats list and an open chat are never
 *               read for people, also when a message on them has a word such as "members". It scrolls the list
 *               itself (the tallest one), not the row of photos, and waits for View all to open.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

import android.view.accessibility.AccessibilityNodeInfo

object GroupMemberReader {

    private val WA_PKGS = setOf(WaListenerService.WA, WaListenerService.WAB)
    private const val MAX_MEMBERS = 512
    private const val MAX_SCROLLS = 40

    fun scoped(pkg: String?): Boolean = pkg != null && pkg in WA_PKGS

    // B16: the chats list and an open chat are not Group info, whatever words stand on them
    private fun otherScreen(svc: WaAccessibilityService, root: AccessibilityNodeInfo): Boolean =
        listOf("conversations_row_contact_name", "message_text", "entry").any { svc.findIds(root, it).any { n -> n.isVisibleToUser } }

    fun onGroupInfo(svc: WaAccessibilityService): Boolean {
        val root = svc.whatsAppRoot() ?: return false
        return !otherScreen(svc, root) && GroupReadParse.looksLikeGroupInfo(svc.screenWords())
    }

    // The name of the chat or group in sight: from the top of an open chat, or from Group info. Empty on every other screen.
    fun nameInSight(svc: WaAccessibilityService): String {
        val root = svc.whatsAppRoot() ?: return ""
        if (svc.findIds(root, "conversations_row_contact_name").any { it.isVisibleToUser }) return ""
        val info = onGroupInfo(svc)
        for (id in if (info) listOf("group_title", "conversation_contact_name", "title") else listOf("conversation_contact_name")) {
            val t = svc.findIds(root, id).firstOrNull { it.isVisibleToUser }?.text?.toString()?.trim().orEmpty()
            if (t.isNotEmpty() && !GroupReadParse.skipLabel(t)) return t
        }
        return if (info) GroupReadSession.groupName.ifBlank { "this group" } else ""
    }

    // After the tick: from the open chat to its Group info, by pressing the name at the top. True when Group info is there.
    fun openInfo(svc: WaAccessibilityService): Boolean {
        if (onGroupInfo(svc)) return true
        val root = svc.whatsAppRoot() ?: return false
        val top = svc.findIds(root, "conversation_contact_name").firstOrNull { it.isVisibleToUser } ?: return false
        if (!svc.clickNode(top)) return false
        for (i in 0 until 12) { pause(300); if (onGroupInfo(svc)) { pause(400); return true } }
        return false
    }

    @Volatile private var inside = false   // readAll began on Group info: the page "View all" belongs to it

    fun harvest(svc: WaAccessibilityService): GroupReadParse.Snapshot? {
        if (!GroupReadSession.consented || !GroupReadSession.reading) return null
        val root = svc.whatsAppRoot() ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (!scoped(pkg)) return null
        if (otherScreen(svc, root)) return null
        if (!inside && !GroupReadParse.looksLikeGroupInfo(svc.screenWords())) return null
        val words = svc.screenWords()
        val rows = mutableListOf<GroupReadParse.Row>()
        collectNamedRows(root, pkg, rows)
        if (rows.isEmpty()) collectFallbackRows(root, rows)
        val titles = mutableListOf<String>()
        for (id in listOf("conversation_contact_name", "group_title", "title", "name")) {
            svc.findIds(root, id).forEach { n -> n.text?.toString()?.let { titles.add(it) } }
        }
        val snap = GroupReadParse.snapshot(titles, rows, words, GroupReadSession.groupName)
        return if (snap.groupInfo || GroupReadParse.looksLikeGroupInfo(words)) snap else null
    }

    fun tapViewAll(svc: WaAccessibilityService): Boolean {
        if (!GroupReadSession.reading) return false
        return svc.clickPhrase(listOf("View all", "See all", "view all", "Ona wote", "Tazama wote"))
    }

    fun scroll(svc: WaAccessibilityService): Boolean {
        if (!GroupReadSession.reading) return false
        val root = svc.whatsAppRoot() ?: return false
        val all = mutableListOf<Pair<Int, AccessibilityNodeInfo>>()
        fun walk(n: AccessibilityNodeInfo, depth: Int) {
            if (depth > 40) return
            if (n.isScrollable && n.isVisibleToUser) { val r = android.graphics.Rect(); n.getBoundsInScreen(r); all.add(r.height() to n) }
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, depth + 1) }
        }
        walk(root, 0)
        // a tall list moves the people; a low one is the row of photos
        return all.sortedByDescending { it.first }.any { it.second.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) }
    }

    // Read, tap View all if needed, then scroll until no new members appear or the cap is hit.
    fun readAll(svc: WaAccessibilityService, onTick: (GroupReadParse.Snapshot) -> Unit): GroupReadParse.Snapshot? {
        if (!GroupReadSession.consented || !GroupReadSession.reading) return null
        if (!onGroupInfo(svc)) return null
        inside = true
        try {
        var last: GroupReadParse.Snapshot? = null
        var stagnant = 0
        var seen = 0
        if (tapViewAll(svc)) pause(900)
        for (i in 0 until MAX_SCROLLS) {
            if (!GroupReadSession.reading) break
            val snap = harvest(svc) ?: break
            last = snap
            onTick(snap)
            val now = GroupReadSession.members.size
            if (now >= MAX_MEMBERS) break
            if (now == seen) stagnant++ else stagnant = 0
            seen = now
            // the top of Group info has no people yet: more patience there
            if (stagnant >= (if (now == 0) 10 else 4)) break
            if (!scroll(svc)) {
                if (!tapViewAll(svc)) break
                pause(900)
            }
            pause(350)
        }
        return last
        } finally { inside = false }
    }

    private fun pause(ms: Long) { try { Thread.sleep(ms) } catch (_: InterruptedException) { } }

    private fun collectNamedRows(root: AccessibilityNodeInfo, pkg: String, out: MutableList<GroupReadParse.Row>) {
        val names = mutableListOf<AccessibilityNodeInfo>()
        names.addAll(safeIds(root, pkg, "name"))
        for (n in names) {
            val name = n.text?.toString()?.trim().orEmpty()
            if (name.isEmpty()) continue
            val row = climb(n)
            val detail = firstText(row, listOf("secondary_name_view", "status", "push_name"))
            out.add(GroupReadParse.Row(name, detail))
        }
    }

    private fun collectFallbackRows(root: AccessibilityNodeInfo, out: MutableList<GroupReadParse.Row>) {
        fun walk(n: AccessibilityNodeInfo, depth: Int) {
            if (depth > 40 || out.size > MAX_MEMBERS) return
            if (n.isClickable && n.isVisibleToUser) {
                val texts = ArrayList<String>()
                gatherText(n, texts, 0)
                val useful = texts.map { it.trim() }.filter { it.isNotEmpty() && !GroupReadParse.skipLabel(it) }
                if (useful.isNotEmpty()) {
                    val name = useful[0]
                    val detail = useful.drop(1).firstOrNull { GroupShareFormat.looksLikeNumber(it) } ?: useful.getOrNull(1).orEmpty()
                    out.add(GroupReadParse.Row(name, detail))
                }
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, depth + 1) }
        }
        walk(root, 0)
    }

    private fun safeIds(root: AccessibilityNodeInfo, pkg: String, id: String): List<AccessibilityNodeInfo> =
        try { root.findAccessibilityNodeInfosByViewId("$pkg:id/$id") ?: emptyList() } catch (_: Exception) { emptyList() }

    private fun climb(n: AccessibilityNodeInfo): AccessibilityNodeInfo {
        var row = n
        for (i in 0 until 5) {
            val p = row.parent ?: break
            row = p
            if (row.isClickable) break
        }
        return row
    }

    private fun firstText(row: AccessibilityNodeInfo, ids: List<String>): String {
        val pkg = row.packageName?.toString() ?: return ""
        for (id in ids) {
            val t = safeIds(row, pkg, id).firstOrNull()?.text?.toString()?.trim().orEmpty()
            if (t.isNotEmpty()) return t
        }
        val texts = ArrayList<String>()
        gatherText(row, texts, 0)
        return texts.firstOrNull { GroupShareFormat.looksLikeNumber(it) }.orEmpty()
    }

    private fun gatherText(n: AccessibilityNodeInfo, out: MutableList<String>, depth: Int) {
        if (depth > 8) return
        n.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        n.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
        for (i in 0 until n.childCount) n.getChild(i)?.let { gatherText(it, out, depth + 1) }
    }
}
