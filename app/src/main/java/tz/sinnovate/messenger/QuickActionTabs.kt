/*
 * File: QuickActionTabs.kt
 * Purpose: A076 – which buttons the Actions tab's "Quick actions" sheet shows, in which order, and in which tab.
 * What it does: - Keeps a list of tabs. Each tab has an id, a name and an ordered list of action ids. The first tab,
 *                 "Main", always exists and cannot be deleted; with no saved setup it holds the six actions in the order
 *                 the sheet showed before A076 (so nothing looks different until you change it).
 *               - The same action may be in several tabs. "Close" is not an action here: the sheet always ends with it.
 *               - Saved as JSON in its own small preferences file (quick_action_tabs), so no existing setting is renamed
 *                 and an app update keeps it. A broken or empty save falls back to the default.
 *               - The selected tab is remembered so the sheet reopens on it.
 *               - The existing per-button switches (qa_reply / qa_course in Prefs) still hide Reply / Course link.
 *               A077: words() gives each action's search words for the editor's search bar; matches() is the rule.
 * Created: 2026-12-13 (A076); search 2026-12-13 (A077)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object QuickActionTabs {

    // [P001] The actions a tab can hold (ids are stored; labels come from the sheet)
    const val REPLY = "reply"
    const val COURSE = "course"
    const val CREATE_POST = "create_post"
    const val SELECT_SENDER = "select_sender"
    const val MORE = "more"
    const val FLOATING = "floating"
    val ALL = listOf(REPLY, COURSE, CREATE_POST, SELECT_SENDER, MORE, FLOATING)

    const val MAIN_ID = "main"
    const val MAX_TABS = 8
    const val MAX_NAME = 20
    private const val FILE = "quick_action_tabs"

    data class Tab(val id: String, val name: String, val items: List<String>)

    // Plain names used in the editor
    fun title(id: String): String = when (id) {
        REPLY -> "Reply with SINNO / Draft reply"
        COURSE -> "Send course link"
        CREATE_POST -> "Create post"
        SELECT_SENDER -> "Select & Sender"
        MORE -> "More actions"
        else -> "Floating buttons"
    }

    // A077: extra words the editor's search bar also finds (what the button does)
    fun words(id: String): String = when (id) {
        REPLY -> "reply sinno draft answer ai writes sends whatsapp chat jibu"
        COURSE -> "course link send svt kozi"
        CREATE_POST -> "create post new campaign status chapisho"
        SELECT_SENDER -> "select sender saved posts share whatsapp"
        MORE -> "more actions pause ai sleep schedule group tools"
        else -> "floating buttons extra bubble chats screens"
    }

    // Every word typed must appear in the name or the search words (case does not matter)
    fun matches(id: String, query: String): Boolean {
        val hay = (title(id) + " " + words(id)).lowercase()
        return query.lowercase().split(" ").filter { it.isNotBlank() }.all { hay.contains(it) }
    }

    fun defaults(): List<Tab> = listOf(Tab(MAIN_ID, "Main", ALL))

    // [P002] Read / clean / write the saved tabs
    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun parse(json: String?): List<Tab> {
        if (json.isNullOrBlank()) return defaults()
        return try {
            val a = JSONArray(json)
            val out = mutableListOf<Tab>()
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                if (id.isEmpty() || out.any { it.id == id }) continue
                val arr = o.optJSONArray("items") ?: JSONArray()
                val items = (0 until arr.length()).map { arr.optString(it) }.filter { it in ALL }.distinct()
                out.add(Tab(id, cleanName(o.optString("name"), if (id == MAIN_ID) "Main" else "Tab"), items))
            }
            normalize(out)
        } catch (_: Exception) { defaults() }
    }

    // Main first, at most MAX_TABS
    fun normalize(tabs: List<Tab>): List<Tab> {
        val main = tabs.firstOrNull { it.id == MAIN_ID } ?: defaults()[0]
        return (listOf(main) + tabs.filter { it.id != MAIN_ID }).take(MAX_TABS)
    }

    fun cleanName(s: String, fallback: String): String = s.trim().replace("\n", " ").take(MAX_NAME).ifBlank { fallback }

    fun toJson(tabs: List<Tab>): String {
        val a = JSONArray()
        tabs.forEach { t -> a.put(JSONObject().put("id", t.id).put("name", t.name).put("items", JSONArray(t.items))) }
        return a.toString()
    }

    fun load(ctx: Context): List<Tab> = parse(sp(ctx).getString("tabs", null))
    fun save(ctx: Context, tabs: List<Tab>) = sp(ctx).edit().putString("tabs", toJson(normalize(tabs))).apply()

    fun selected(ctx: Context): String = sp(ctx).getString("selected", MAIN_ID) ?: MAIN_ID
    fun setSelected(ctx: Context, id: String) = sp(ctx).edit().putString("selected", id).apply()

    // The tab the sheet shows: the remembered one, or Main when it was deleted
    fun current(tabs: List<Tab>, selectedId: String): Tab = tabs.firstOrNull { it.id == selectedId } ?: tabs[0]

    // [P003] Editing rules (pure, mirrored in tools/test_quick_tabs_a076.py)
    fun newId(tabs: List<Tab>): String {
        var n = tabs.size
        while (tabs.any { it.id == "t$n" }) n++
        return "t$n"
    }

    fun addTab(tabs: List<Tab>, name: String): List<Tab> =
        if (tabs.size >= MAX_TABS) tabs else tabs + Tab(newId(tabs), cleanName(name, "Tab ${tabs.size + 1}"), emptyList())

    fun renameTab(tabs: List<Tab>, id: String, name: String): List<Tab> =
        tabs.map { if (it.id == id) it.copy(name = cleanName(name, it.name)) else it }

    fun deleteTab(tabs: List<Tab>, id: String): List<Tab> = if (id == MAIN_ID) tabs else tabs.filter { it.id != id }

    // Tick on = add at the end of the tab, tick off = remove
    fun setShown(tabs: List<Tab>, tabId: String, action: String, on: Boolean): List<Tab> = tabs.map { t ->
        if (t.id != tabId) t
        else if (on) (if (action in t.items) t else t.copy(items = t.items + action))
        else t.copy(items = t.items.filter { it != action })
    }

    // Move a shown action one place up (-1) or down (+1)
    fun move(tabs: List<Tab>, tabId: String, action: String, dir: Int): List<Tab> = tabs.map { t ->
        if (t.id != tabId) return@map t
        val i = t.items.indexOf(action)
        val j = i + dir
        if (i < 0 || j < 0 || j >= t.items.size) t
        else t.copy(items = t.items.toMutableList().apply { val x = this[i]; this[i] = this[j]; this[j] = x })
    }
}
