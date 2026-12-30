/*
 * File: SearchLines.kt
 * Purpose: SIN-A24 (B17) – show every sentence that has the searched word, and go straight to it (asked by Ismail, 29 Dec 2026, 18:58).
 * What it does: split() cuts a text into sentences; hits() keeps those that have every searched word (only when there is none, those with a
 *               word of the same meaning); mark() highlights the word. fromHelp() gives the sentences of the help texts for each place of the
 *               search. Lines for the box "Search settings" come from what stands on the Settings screen itself (inView). A pressed
 *               sentence is remembered (aim) and the next screen looks for the very control or line that says it, scrolls there and lights
 *               it up (land, called by LookActivity). split and hits have no Android calls and are mirrored in tools/test_search_b17.py.
 * Created: 2026-12-29 (B17)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView

object SearchLines {

    // text = the sentence, key = the help key of its control ("" = the words stand on the screen itself), name = the control's name
    data class Line(val text: String, val key: String = "", val name: String = "")

    const val MAX_PER_PLACE = 40

    // Help keys that belong to a place, beside SearchIndex.HELP_PREFIX (made from the marks in SettingsActivity and the screens)
    val HELP_KEYS: Map<String, String> = mapOf(
        "updates" to "settings:updates", "reply_in_groups" to "settings:chats", "hide_groups_waiting" to "settings:chats", "settings_chats" to "settings:chats",
        "confirm_clear" to "settings:lists", "keep_answered" to "settings:lists", "settings_backup" to "settings:backup", "settings_photos" to "settings:photos",
        "settings_knowledge" to "settings:knowledge", "floating" to "settings:floating", "lock_screen" to "settings:floating", "settings_timing" to "settings:timing",
        "reply_delay" to "settings:timing", "reply_delay_random" to "settings:timing", "max_per_day" to "settings:timing", "pause" to "settings:timing",
        "settings_sleep" to "settings:sleep", "time_format" to "settings:sleep", "settings_quiet" to "settings:quiet", "about" to "settings:about", "version" to "settings:about",
        "app_settings" to "settings:about", "all_settings_profile" to "settings:about", "answer_all_waiting" to "settings:auto_status", "save_size" to "settings:text",
        "look_mode" to "settings:text", "top_style" to "settings:text", "add_after_reply" to "settings:send", "default_group_dropdown" to "settings:send",
        "quote_not_latest" to "settings:send", "post_check_dropdown" to "settings:send", "check_invite_after_reply" to "settings:group", "ask_before_invite" to "settings:group",
        "link_preview_wait" to "settings:group", "ps_mode" to "settings:ai_jobs", "ir_open" to "settings:ai_jobs", "biz_intake_open" to "settings:ai_jobs",
        "reply_review" to "settings:ai_jobs", "ai_jobs" to "settings:ai_jobs", "settings_ai" to "settings:ai", "ai" to "settings:ai", "customer_buttons" to "screen:customer_buttons",
        "tab_handled" to "tab:" + NavShell.TAB_HANDLED, "tab_leads" to "tab:" + NavShell.TAB_LEADS, "tab_officer" to "tab:" + NavShell.TAB_OFFICER,
        "tab_waiting" to "tab:" + NavShell.TAB_WAITING, "tab_quick" to "tab:" + NavShell.TAB_QUICK, "tab_images" to "tab:" + NavShell.IMAGES, "tab_train_ai" to "tab:" + NavShell.TRAIN_AI,
        "tab_home" to "tab:" + NavShell.TAB_HOME
    )
    val MORE_PREFIX: Map<String, String> = mapOf(
        "lt_" to "screen:link_tools", "ms_" to "screen:messages_to_send", "ma_" to "screen:mistake_alerts", "aud_" to "screen:inspector", "leads_" to "tab:" + NavShell.TAB_LEADS,
        "projects_" to "screen:minutes_inbox", "bell_" to "screen:bell", "gk_" to "screen:groups", "ml_" to "screen:message_log", "signup_" to "screen:profile"
    )
    // Everything that is not on one screen only: the title bar, the floating panel, the set-up check
    const val EVERYWHERE = "tab:home#buttons"

    fun placeOf(key: String): String =
        HELP_KEYS[key] ?: MORE_PREFIX.entries.firstOrNull { key.startsWith(it.key) }?.value
            ?: SearchIndex.HELP_PREFIX.entries.firstOrNull { key.startsWith(it.key) }?.value ?: EVERYWHERE

    // ---------------- pure ----------------

    fun split(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+|\\s*\\n+\\s*")).map { it.trim() }.filter { it.length > 1 }

    private fun low(s: String) = s.lowercase()
    fun parts(query: String): List<String> = low(query).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    fun has(line: String, words: List<String>): Boolean { val l = low(line); return words.isNotEmpty() && words.all { l.contains(it) } }

    // The words to look for: what was typed; when no line has it, one word of the same meaning at a time
    fun hits(lines: List<Line>, query: String, same: List<String> = emptyList()): List<Line> {
        val direct = lines.filter { has(it.text, parts(query)) }
        if (direct.isNotEmpty() || same.isEmpty()) return direct
        return lines.filter { l -> same.any { it.length > 2 && has(l.text, listOf(low(it))) } }
    }

    // Where the word stands in the sentence: start to end, no overlaps
    fun spots(line: String, query: String, same: List<String> = emptyList()): List<IntRange> {
        val l = low(line)
        var words = parts(query)
        if (!has(line, words)) words = same.map { low(it) }.filter { it.length > 2 && l.contains(it) }
        val on = BooleanArray(line.length)
        for (w in words) { var i = l.indexOf(w); while (i >= 0) { for (k in i until minOf(i + w.length, on.size)) on[k] = true; i = l.indexOf(w, i + w.length) } }
        val out = ArrayList<IntRange>()
        var from = -1
        for (i in 0..on.size) { val o = i < on.size && on[i]; if (o && from < 0) from = i; if (!o && from >= 0) { out.add(from until i); from = -1 } }
        return out
    }

    // ---------------- where the sentences come from ----------------

    // place -> the sentences of its help texts that have the word
    fun fromHelp(query: String, same: List<String>): Map<String, List<Line>> {
        val all = LinkedHashMap<String, ArrayList<Line>>()
        for (k in HelpTexts.keys()) {
            val name = HelpTexts.title(k)
            val into = all.getOrPut(placeOf(k)) { ArrayList() }
            into.add(Line(name, k))
            split(HelpTexts[k] ?: "").forEach { into.add(Line(it, k, name)) }
        }
        val direct = all.values.any { l -> l.any { has(it.text, parts(query)) } }
        return all.mapValues { (_, l) -> hits(l, query, if (direct) emptyList() else same).distinctBy { it.text } }.filterValues { it.isNotEmpty() }
    }

    // Every sentence that stands on a piece of the Settings screen, with the view that says it. What a person typed in a box is left out.
    fun inView(root: View): List<Pair<Line, View>> {
        val out = ArrayList<Pair<Line, View>>()
        fun walk(v: View) {
            if (v is EditText) v.hint?.let { h -> out.add(Line(h.toString()) to v) }
            else if (v is TextView) split(v.text?.toString() ?: "").forEach { out.add(Line(it) to v) }
            InfoMode.keyOf(v)?.let { k -> split(HelpTexts[k] ?: "").forEach { out.add(Line(it, k, HelpTexts.title(k)) to v) } }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out.distinctBy { it.first.text }
    }

    // ---------------- drawing ----------------

    fun mark(line: String, query: String, same: List<String> = emptyList()): CharSequence {
        val s = SpannableString(line)
        for (r in spots(line, query, same)) {
            s.setSpan(BackgroundColorSpan(Look.warnBg), r.first, r.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            s.setSpan(ForegroundColorSpan(Look.warnText), r.first, r.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            s.setSpan(StyleSpan(Typeface.BOLD), r.first, r.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return s
    }

    // ---------------- going there ----------------

    private var goal: Line? = null
    private var goalAt = 0L
    fun aim(line: Line) { goal = line; goalAt = System.currentTimeMillis() }

    // Called when a screen comes to the front. It looks a few times, because some screens draw their parts a little later.
    fun land(act: Activity) {
        val g = goal ?: return
        if (act is SearchActivity) return
        if (System.currentTimeMillis() - goalAt > 8_000L) { goal = null; return }
        val root = act.window.decorView
        fun look(left: Int) {
            if (goal !== g || act.isFinishing) return
            val v = find(root, g)
            if (v != null) { goal = null; show(v) } else if (left > 0) root.postDelayed({ look(left - 1) }, 450) else goal = null
        }
        root.postDelayed({ look(6) }, 650)
    }

    private fun find(root: View, g: Line): View? {
        var hit: View? = null
        fun walk(v: View) {
            if (hit != null || v.visibility != View.VISIBLE) return
            val said = if (g.key.isNotEmpty()) InfoMode.keyOf(v) == g.key
                else (v is TextView && (v.text?.contains(g.text) == true || v.hint?.contains(g.text) == true))
            if (said) { hit = v; return }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return hit
    }

    // Bring it to the middle of the screen and light it up three times
    fun show(v: View) {
        var p: View? = v.parent as? View
        while (p != null && p !is android.widget.ScrollView) p = p.parent as? View
        val scroll = p as? android.widget.ScrollView
        if (scroll != null) {
            val r = Rect()
            v.getDrawingRect(r)
            try { scroll.offsetDescendantRectToMyCoords(v, r); scroll.scrollTo(0, (r.top - scroll.height / 3).coerceAtLeast(0)) } catch (_: Exception) { }
        } else v.requestRectangleOnScreen(Rect(0, 0, v.width, v.height), false)
        val before = v.foreground
        val light = ColorDrawable((Look.warnEdge and 0x00FFFFFF) or 0x55000000)
        for (i in 0 until 6) v.postDelayed({ v.foreground = if (i % 2 == 0) light else before }, 200L + i * 420L)
    }
}
