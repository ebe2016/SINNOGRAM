/*
 * File: GroupsActivity.kt
 * Purpose: The screens of the two separate group features, as approved by Ismail on 26 Dec 2026 (SINNOGRAM_GROUPS_ver001).
 * What it does: Group knowledge (its switch, the groups to read, what is off and how to switch it on, the backup line),
 *               What was learned (New, Used, Left out), Search the backup, and Group replies (its own switch, and Off, Ask me
 *               or By itself for each group). Turning one feature on or off never changes the other.
 * Created: 2026-12-26 (B06)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class GroupsActivity : LookActivity() {

    companion object {
        const val KNOWLEDGE = "knowledge"
        const val LEARNED = "learned"
        const val SEARCH = "search"
        const val REPLIES = "replies"
        private const val PAGE = "page"
        fun intent(ctx: Context, page: String): Intent = Intent(ctx, GroupsActivity::class.java).putExtra(PAGE, page)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        fun open(ctx: Context, page: String) {
            val i = Intent(ctx, GroupsActivity::class.java).putExtra(PAGE, page)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private data class G(val key: String, val name: String)

    private lateinit var prefs: Prefs
    private val io = Executors.newSingleThreadExecutor()
    private var page = KNOWLEDGE
    private var tab = GroupFeatures.NEW
    private var busy = ""            // what is running now ("Looking…"), shown on its button
    private var note = ""            // the result of the last button
    private var stats: Map<String, GroupKnowledge.Stat> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        page = savedInstanceState?.getString(PAGE) ?: intent?.getStringExtra(PAGE) ?: KNOWLEDGE
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        page = i?.getStringExtra(PAGE) ?: page
        build()
    }

    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putString(PAGE, page) }

    override fun onResume() { super.onResume(); if (page != SEARCH) build() }

    override fun onDestroy() { io.shutdown(); super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        back()
    }

    private fun back() { if (page == LEARNED || page == SEARCH) go(KNOWLEDGE) else finish() }
    private fun go(p: String) { page = p; note = ""; build() }

    private var shown = ""
    private fun build() {
        // the same screen drawn again keeps its place
        val y = if (shown == page + tab) window.decorView.findViewWithTag<View>("sinno_scroll")?.scrollY ?: 0 else 0
        shown = page + tab
        draw()
        if (y > 0) window.decorView.findViewWithTag<View>("sinno_scroll")?.let { v -> v.post { v.scrollTo(0, y) } }
    }

    private fun draw() {
        when (page) { LEARNED -> learned(); SEARCH -> search(); REPLIES -> replies(); else -> knowledge() }
    }

    // ---- small pieces ----
    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun screen(title: String) = UiKit.screen(this, title, onGear = null, onBack = { back() }, showGear = false)
    private fun words(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false) = ProjectsUi.words(this, s, d, color, bold)
    private fun put(c: LinearLayout, v: View) = c.addView(v, ProjectsUi.wide(0, dp(12)))
    private fun heading(c: LinearLayout, s: String) = c.addView(ProjectsUi.words(this, s, 1f, heading = true), ProjectsUi.wide(dp(4), dp(8)))
    private fun small(c: LinearLayout, s: String) = c.addView(words(s, -1f, Look.sub), ProjectsUi.wide(0, dp(12)))
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    private fun twoLines(a: String, b: String): LinearLayout = ProjectsUi.column(this).apply {
        addView(words(a, 0f, bold = true)); if (b.isNotBlank()) addView(words(b, -1.5f, Look.sub))
    }

    private fun mainSwitch(c: LinearLayout, title: String, sub: String, help: String, on: Boolean, change: (Boolean) -> Unit) {
        val p = ProjectsUi.panel(this)
        val r = ProjectsUi.rowOf(this)
        r.addView(twoLines(title, sub), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val s = Switch(this).apply { isChecked = on; contentDescription = title; minHeight = dp(48); setOnCheckedChangeListener { _, v -> change(v) } }
        InfoMode.mark(s, help)
        r.addView(s)
        p.addView(r)
        put(c, p)
    }

    private fun link(a: String, b: String, help: String, icon: Int = R.drawable.ic_nl_chevron, tap: () -> Unit): View = ProjectsUi.rowOf(this).apply {
        minimumHeight = dp(56); isClickable = true; isFocusable = true
        addView(twoLines(a, b), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(ProjectsUi.icon(this@GroupsActivity, icon, Look.brandText, 20))
        contentDescription = "$a. $b"
        InfoMode.mark(this, help)
        setOnClickListener { if (!InfoMode.on) tap() }
    }

    // Every group SINNOGRAM has seen, and every group already chosen; each name once
    private fun groups(): List<G> {
        val out = LinkedHashMap<String, G>()
        prefs.gkGroups.forEach { out[GroupFeatures.nameKey(it.name)] = G(it.key, it.name) }
        ChatStore(this).groupChats().forEach { c ->
            val k = GroupFeatures.nameKey(c.name)
            if (k.isNotEmpty() && (k !in out || out[k]!!.key.isBlank())) out[k] = G(c.key, GroupFeatures.cleanName(c.name))
        }
        return out.values.sortedBy { it.name.lowercase() }
    }

    // What is off and how to switch it on
    private fun needs(c: LinearLayout) {
        for (n in GroupHealth.needs(this)) {
            if (page == REPLIES && n.id == "signin") continue      // the backup belongs to Group knowledge
            val p = ProjectsUi.panel(this)
            p.addView(words(n.title, 0f, Look.badText, true))
            p.addView(words(n.text, -1f, Look.sub), ProjectsUi.wide(dp(2), dp(10)))
            p.addView(ProjectsUi.action(this, n.button) {
                if (n.id == "muted") checkGroups()
                else try { startActivity(GroupHealth.openIntent(this, n.id)) } catch (_: Exception) { toast("Open Android's settings and look for SINNOGRAM") }
            })
            put(c, p)
        }
    }

    private fun checkGroups() {
        if (busy.isNotEmpty()) return
        AlertDialog.Builder(this).setTitle("Look at the groups in WhatsApp?")
            .setMessage("WhatsApp opens for a moment. SINNOGRAM goes through the chats list, and switches on each group you chose that is muted. That group makes a sound again. Nothing is sent.")
            .setPositiveButton("Look now") { _, _ ->
                busy = "check"; build()
                GroupHealth.checkGroupsNow(this) { s ->
                    busy = ""; note = s
                    if (!isDestroyed) { build(); toast(s); try { startActivity(intent(this, page)) } catch (_: Exception) { } }
                }
            }.setNegativeButton("Cancel", null).show()
    }

    // ---- [P001] Group knowledge ----
    private fun knowledge() {
        val c = screen("Group knowledge")
        mainSwitch(c, "Read and back up", "This feature only reads. It never sends anything.", "gk_switch", prefs.gkOn) { on ->
            prefs.gkOn = on
            if (on) { GroupHealth.checkSoon(this); GroupKnowledge.syncSoon(this, 2_000L) }
            c.post { build() }
        }
        if (prefs.gkOn) needs(c)

        val all = groups()
        val ticked = all.count { GroupFeatures.picked(prefs.gkGroups, it.key, it.name) }
        heading(c, "Groups to read" + if (all.isEmpty()) "" else "  $ticked of ${all.size}")
        val p = ProjectsUi.panel(this, 14, 6)
        if (all.isEmpty()) p.addView(words("A group appears here after its first message. You can also add it by its name.", -1f, Look.sub), ProjectsUi.wide(dp(8), dp(8)))
        all.forEachIndexed { n, g ->
            if (n > 0) p.addView(ProjectsUi.hair(this))
            val on = GroupFeatures.picked(prefs.gkGroups, g.key, g.name)
            val st = stats[GroupFeatures.nameKey(g.name)]
            val r = ProjectsUi.rowOf(this).apply { minimumHeight = dp(56) }
            r.addView(twoLines(g.name, when {
                st != null -> (if (st.count == 1) "1 message" else "${st.count} messages") + ", last ${SleepSchedule.dateTime(st.last, prefs)}" + if (on) "" else ". Not read now"
                on -> "No messages yet"
                else -> "Not read"
            }), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val box = CheckBox(this).apply {
                isChecked = on; contentDescription = "Read ${g.name}"; minWidth = dp(48); minHeight = dp(48)
                setOnCheckedChangeListener { _, v -> prefs.gkGroups = GroupFeatures.pick(prefs.gkGroups, g.key, g.name, v); GroupHealth.checkSoon(this@GroupsActivity); c.post { build() } }
            }
            InfoMode.mark(box, "gk_tick")
            r.addView(box)
            r.setOnClickListener { if (!InfoMode.on) box.toggle() }
            p.addView(r)
        }
        put(c, p)
        c.addView(ProjectsUi.action(this, "Add a group by its name", 1) { addByName() }, ProjectsUi.wide(0, dp(12)))

        val more = ProjectsUi.panel(this, 14, 6)
        val fresh = prefs.gkLearned.count { it.state == GroupFeatures.NEW }
        more.addView(link("What was learned", if (fresh == 0) "Nothing new" else if (fresh == 1) "1 new thing to look at" else "$fresh new things to look at", "gk_learned") { go(LEARNED) })
        more.addView(ProjectsUi.hair(this))
        more.addView(link("Search the backup", "Any word, name or date", "gk_search", R.drawable.ic_nl_search) { go(SEARCH) })
        more.addView(ProjectsUi.hair(this))
        more.addView(link("Add older messages", "From WhatsApp: Export chat, then SINNOGRAM", "gk_older") { ImportActivity.openForGroup(this) })
        more.addView(ProjectsUi.hair(this))
        more.addView(link("Check my groups now", if (busy == "check") "Looking in WhatsApp…" else "Finds muted groups and switches them on", "gk_check") { checkGroups() })
        put(c, more)
        if (note.isNotBlank()) small(c, note)
        if (prefs.gkOn && prefs.gkSyncStatus.isNotBlank()) small(c, prefs.gkSyncStatus)
        small(c, "SINNOGRAM reads groups from WhatsApp's notifications. It can miss messages while you have that group open. Photos and voice notes are not saved.")
        loadStats()
    }

    private fun loadStats() {
        io.execute {
            val s = GroupKnowledge.stats(this)
            runOnUiThread { if (!isDestroyed && s != stats) { stats = s; if (page == KNOWLEDGE) build() } }
        }
    }

    private fun addByName() {
        val box = UiKit.input(this, "The name exactly as in WhatsApp", "")
        val hold = LinearLayout(this).apply { setPadding(dp(20), dp(8), dp(20), 0); addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) }
        AlertDialog.Builder(this).setTitle("Add a group").setView(hold)
            .setPositiveButton("Add") { _, _ ->
                val n = GroupFeatures.cleanName(box.text.toString())
                if (n.isNotBlank()) {
                    prefs.gkGroups = GroupFeatures.pick(prefs.gkGroups, "", n, true)
                    GroupHealth.checkSoon(this); build()
                }
            }.setNegativeButton("Cancel", null).show()
    }

    // ---- [P002] What was learned ----
    private fun learned() {
        val c = screen("What was learned")
        val all = prefs.gkLearned
        val tabs = ProjectsUi.rowOf(this)
        listOf(GroupFeatures.NEW to "New", GroupFeatures.USED to "Used", GroupFeatures.LEFT to "Left out").forEach { (id, name) ->
            val n = all.count { it.state == id }
            tabs.addView(choice(if (n == 0) name else "$name $n", tab == id) { tab = id; build() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        }
        put(c, tabs)
        val show = all.filter { it.state == tab }.sortedWith(compareByDescending<GroupFeatures.Learned> { it.asked }.thenByDescending { it.time })
        if (show.isEmpty()) small(c, when (tab) {
            GroupFeatures.NEW -> "Nothing new now."
            GroupFeatures.USED -> "The AI uses nothing from the groups yet."
            else -> "Nothing was left out."
        })
        show.take(60).forEach { x ->
            val p = ProjectsUi.panel(this)
            p.addView(words(if (x.asked > 1) "Question asked ${x.asked} times" else "Useful answer", -1.5f, Look.brandText, true))
            p.addView(words(x.question, 0f, bold = true), ProjectsUi.wide(dp(6), dp(4)))
            p.addView(words(x.answer))
            p.addView(words(x.group + if (x.state == GroupFeatures.NEW) ". Check it before you use it." else "", -1.5f, Look.sub), ProjectsUi.wide(dp(4), dp(10)))
            val r = ProjectsUi.rowOf(this)
            fun half() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            fun set(s: String) { prefs.gkLearned = GroupFeatures.setState(prefs.gkLearned, x.id, s); build() }
            if (x.state != GroupFeatures.LEFT) r.addView(ProjectsUi.action(this, "Leave out", 1) { set(GroupFeatures.LEFT) }.also { InfoMode.mark(it, "gk_leave") }, half())
            if (x.state == GroupFeatures.NEW) r.addView(View(this), LinearLayout.LayoutParams(dp(10), 1))
            if (x.state != GroupFeatures.USED) r.addView(ProjectsUi.action(this, "Use it") { set(GroupFeatures.USED) }.also { InfoMode.mark(it, "gk_use") }, half())
            p.addView(r)
            put(c, p)
        }
        if (tab == GroupFeatures.NEW) c.addView(ProjectsUi.action(this, if (busy == "learn") "Reading the messages…" else "Look for new things now", 1) {
            if (busy.isEmpty()) {
                busy = "learn"; build()
                GroupKnowledge.learnNow(this) { s -> busy = ""; note = s; if (!isDestroyed && page == LEARNED) build() }
            }
        }.also { InfoMode.mark(it, "gk_learn_now") }, ProjectsUi.wide(0, dp(12)))
        val last = note.ifBlank { prefs.gkLearnStatus }
        if (last.isNotBlank() && tab == GroupFeatures.NEW) small(c, last)
        small(c, "The AI uses a thing with customers only after you tap Use it. Names and phone numbers are taken out before the AI reads the messages.")
    }

    // ---- [P003] Search the backup ----
    private fun search() {
        val c = screen("Search the backup")
        val found = ProjectsUi.column(this)
        var turn = 0
        fun run(q: String) {
            turn++
            val mine = turn
            io.execute {
                val rows = if (q.trim().length < 2) emptyList() else GroupKnowledge.search(this, q)
                runOnUiThread {
                    if (isDestroyed || mine != turn) return@runOnUiThread
                    found.removeAllViews()
                    if (q.trim().length < 2) small(found, "Write a word, a name, or a date such as 26 Dec 2026.")
                    else if (rows.isEmpty()) small(found, "Nothing found.")
                    else small(found, if (rows.size == 1) "1 message" else if (rows.size >= 100) "The newest 100 messages" else "${rows.size} messages")
                    rows.forEach { m ->
                        val p = ProjectsUi.panel(this)
                        p.addView(words(m.group + ", " + SleepSchedule.dateTime(m.time, prefs), -1.5f, Look.sub))
                        if (m.sender.isNotBlank()) p.addView(words(m.sender, -0.5f, Look.brandText, true))
                        p.addView(words(m.text).apply { setTextIsSelectable(true) })
                        put(found, p)
                    }
                }
            }
        }
        val box = UiKit.searchBox(this, "Any word, name or date") { run(it) }
        InfoMode.mark(box, "gk_search")
        c.addView(box, ProjectsUi.wide(0, dp(12)))
        c.addView(found)
        run("")
    }

    // ---- [P004] Group replies ----
    private fun choice(label: String, on: Boolean, tap: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; minHeight = dp(48)
        typeface = if (on) Look.bold else Look.regular
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, UiKit.textSize(this@GroupsActivity) * 0.92f)
        setTextColor(if (on) 0xFFFFFFFF.toInt() else Look.ink)
        background = Look.box(this@GroupsActivity, if (on) Look.fill else Look.neutral, 12)
        setPadding(dp(4), dp(8), dp(4), dp(8))
        isSelected = on; isFocusable = true
        contentDescription = label + if (on) ", chosen" else ""
        setOnClickListener { if (!InfoMode.on && !on) tap() }
    }

    private fun replies() {
        val c = screen("Group replies")
        mainSwitch(c, "Reply in groups", "Off means that no group gets an answer.", "reply_in_groups", prefs.groups) { on ->
            prefs.groups = on; GroupHealth.checkSoon(this); c.post { build() }
        }
        if (prefs.groups) needs(c)
        heading(c, "What may it do in each group?")
        val all = groups()
        val p = ProjectsUi.panel(this, 14, 8)
        if (all.isEmpty()) p.addView(words("A group appears here after its first message.", -1f, Look.sub), ProjectsUi.wide(dp(8), dp(8)))
        all.forEachIndexed { n, g ->
            if (n > 0) p.addView(ProjectsUi.hair(this))
            p.addView(words(g.name, 0f, bold = true), ProjectsUi.wide(dp(8), dp(6)))
            val mode = prefs.groupReplyMode(g.key, g.name)
            val r = ProjectsUi.rowOf(this)
            GroupFeatures.MODES.forEachIndexed { i, (id, label) ->
                val b = choice(label, id == mode) { setMode(g, id) }
                b.contentDescription = g.name + ": " + b.contentDescription
                InfoMode.mark(b, "group_replies")
                r.addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = dp(6) })
            }
            p.addView(r, ProjectsUi.wide(0, dp(10)))
        }
        put(c, p)
        val k = ProjectsUi.panel(this)
        k.addView(words("Off: no answer.", -1f))
        k.addView(words("Ask me: it writes an answer and waits for your yes in Chats.", -1f), ProjectsUi.wide(dp(4), dp(4)))
        k.addView(words("By itself: it sends without asking.", -1f))
        put(c, k)
        small(c, "A group can be read without being answered, and the other way round.")
        if (note.isNotBlank()) small(c, note)
    }

    private fun setMode(g: G, mode: String) {
        fun save() { prefs.setGroupReplyMode(g.key, g.name, mode); GroupHealth.checkSoon(this); build() }
        if (mode != GroupFeatures.AUTO) { save(); return }
        AlertDialog.Builder(this).setTitle("Answer by itself in ${g.name}?")
            .setMessage("SINNOGRAM will send answers in this group without asking you. Quiet hours, sleep and the list of chats it never answers still count.")
            .setPositiveButton("Yes, by itself") { _, _ -> save() }.setNegativeButton("Cancel", null).show()
    }
}
