/*
 * File: QuickActionsEditActivity.kt
 * Purpose: A076 – the editor opened from the ⚙ on the Actions tab's "Quick actions" sheet.
 * What it does: - Tabs card: one chip per tab (tap to edit it), ＋ Add tab, Rename and Delete for the chosen tab.
 *                 "Main" can be renamed but not deleted. Up to 8 tabs.
 *               - Buttons card for the chosen tab: a tick for every action (ticked = shown in this tab) and ▲ / ▼ to
 *                 change the order of the shown ones. Shown actions are listed first, in the order the sheet uses.
 *               - Every change is saved at once (QuickActionTabs); the sheet uses it the next time it opens.
 *               - "Close" always stays at the bottom of the sheet, so it is not in the list.
 *               A077: a search bar under "Buttons in …" filters the list while you type (name or what the button
 *                 does); ✕ clears it. The text stays while you tick or move buttons.
 * Created: 2026-12-13 (A076); search 2026-12-13 (A077)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class QuickActionsEditActivity : Activity() {

    companion object {
        fun open(ctx: Context) {
            val i = Intent(ctx, QuickActionsEditActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private var tabs: List<QuickActionTabs.Tab> = QuickActionTabs.defaults()
    private var editing = QuickActionTabs.MAIN_ID
    private var query = ""          // A077: search bar text
    private var refocusSearch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabs = QuickActionTabs.load(this)
        editing = QuickActionTabs.current(tabs, QuickActionTabs.selected(this)).id
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)

    private fun commit(next: List<QuickActionTabs.Tab>) {
        refocusSearch = query.isNotBlank()
        tabs = QuickActionTabs.normalize(next)
        QuickActionTabs.save(this, tabs)
        if (tabs.none { it.id == editing }) editing = QuickActionTabs.MAIN_ID
        build()
    }

    // [P001] The screen
    private fun build() {
        val c = UiKit.screen(this, "Quick actions", onGear = null, onBack = { finish() }, showGear = false)
        val tab = QuickActionTabs.current(tabs, editing)

        // ---- tabs ----
        val tc = UiKit.card(this, "Tabs", "🗂")
        InfoMode.mark(tc, "qa_tabs")
        tc.addView(muted("Each tab is its own collection of buttons. Tap a tab to change its buttons."))
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.forEach { t -> chips.addView(chip(t.name, t.id == tab.id) { editing = t.id; query = ""; build() }) }
        tc.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(chips) })
        if (tabs.size < QuickActionTabs.MAX_TABS) {
            tc.addView(UiKit.button(this, "＋  Add tab", primary = false) {
                askName("New tab", "") { name ->
                    val next = QuickActionTabs.addTab(tabs, name)
                    if (next.size > tabs.size) editing = next.last().id
                    commit(next)
                }
            })
        } else tc.addView(muted("You have the most tabs (${QuickActionTabs.MAX_TABS})."))
        tc.addView(UiKit.button(this, "✏  Rename \"${tab.name}\"", primary = false) {
            askName("Rename tab", tab.name) { name -> commit(QuickActionTabs.renameTab(tabs, tab.id, name)) }
        })
        if (tab.id != QuickActionTabs.MAIN_ID) {
            tc.addView(UiKit.button(this, "🗑  Delete \"${tab.name}\"", primary = false) {
                AlertDialog.Builder(this).setTitle("Delete tab \"${tab.name}\"?")
                    .setMessage("Its buttons stay in the other tabs.")
                    .setPositiveButton("Delete") { _, _ -> commit(QuickActionTabs.deleteTab(tabs, tab.id)) }
                    .setNegativeButton("Cancel", null).show()
            })
        } else tc.addView(muted("Main is always there and cannot be deleted."))
        c.addView(tc)

        // ---- buttons in this tab ----
        val bc = UiKit.card(this, "Buttons in \"${tab.name}\"", "⚡")
        InfoMode.mark(bc, "qa_tab_items")
        // A077: search bar – hides the buttons that do not match, without rebuilding the screen
        val rows = mutableListOf<Pair<String, android.view.View>>()
        val none = muted("No button matches your search.")
        val search = UiKit.searchBox(this, "🔍  Search buttons to add…", query) { q ->
            query = q
            var n = 0
            rows.forEach { (id, v) ->
                val hit = QuickActionTabs.matches(id, q)
                v.visibility = if (hit) android.view.View.VISIBLE else android.view.View.GONE
                if (hit) n++
            }
            none.visibility = if (n == 0) android.view.View.VISIBLE else android.view.View.GONE
        }
        search.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(0, UiKit.dp(this@QuickActionsEditActivity, 4), 0, UiKit.dp(this@QuickActionsEditActivity, 6)) }
        InfoMode.mark(search, "qa_search")
        bc.addView(search)
        bc.addView(muted("Tick to show a button in this tab. ▲ ▼ change the order. Close always stays at the bottom."))
        val order = tab.items + QuickActionTabs.ALL.filter { it !in tab.items }
        order.forEach { id ->
            val shown = id in tab.items
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(CheckBox(this).apply {
                text = QuickActionTabs.title(id)
                isChecked = shown
                setOnCheckedChangeListener { _, on -> commit(QuickActionTabs.setShown(tabs, tab.id, id, on)) }
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (shown) {
                val i = tab.items.indexOf(id)
                row.addView(arrow("▲", "Move up", i > 0) { commit(QuickActionTabs.move(tabs, tab.id, id, -1)) })
                row.addView(arrow("▼", "Move down", i < tab.items.size - 1) { commit(QuickActionTabs.move(tabs, tab.id, id, 1)) })
            }
            bc.addView(row)
            rows.add(id to row)
        }
        bc.addView(none)
        if (tab.items.isEmpty()) bc.addView(muted("No buttons ticked: this tab shows only Close."))
        c.addView(bc)
        // A077: apply the search text again after a rebuild (tick / move) and keep typing where you were
        var n = 0
        rows.forEach { (id, v) ->
            val hit = QuickActionTabs.matches(id, query)
            v.visibility = if (hit) android.view.View.VISIBLE else android.view.View.GONE
            if (hit) n++
        }
        none.visibility = if (n == 0) android.view.View.VISIBLE else android.view.View.GONE
        if (refocusSearch) {
            refocusSearch = false
            search.findViewWithTag<android.widget.EditText>("sinno_search_input")?.let { it.requestFocus(); it.setSelection(it.text.length) }
        }
    }

    // [P002] Small pieces: tab chip, ▲/▼ button, name box
    private fun chip(label: String, on: Boolean, onTap: () -> Unit) = TextView(this).apply {
        text = label
        setTextColor(if (on) android.graphics.Color.WHITE else UiKit.GREEN_DARK)
        textSize = UiKit.textSize(this@QuickActionsEditActivity)
        val p = UiKit.dp(this@QuickActionsEditActivity, 8)
        setPadding(p * 2, p, p * 2, p)
        background = GradientDrawable().apply {
            setColor(if (on) UiKit.GREEN_DARK else android.graphics.Color.WHITE)
            setStroke(UiKit.dp(this@QuickActionsEditActivity, 1), UiKit.GREEN_DARK)
            cornerRadius = UiKit.dp(this@QuickActionsEditActivity, 18).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(0, p, p, p) }
        isSelected = on
        setOnClickListener { onTap() }
    }

    private fun arrow(s: String, desc: String, enabled: Boolean, onTap: () -> Unit) = TextView(this).apply {
        text = s
        contentDescription = desc
        gravity = Gravity.CENTER
        textSize = UiKit.textSize(this@QuickActionsEditActivity) + 2f
        setTextColor(UiKit.GREEN_DARK)
        alpha = if (enabled) 1f else 0.25f
        isEnabled = enabled
        val d = UiKit.dp(this@QuickActionsEditActivity, 44)
        layoutParams = LinearLayout.LayoutParams(d, d)
        setOnClickListener { if (enabled) onTap() }
    }

    private fun askName(title: String, value: String, onOk: (String) -> Unit) {
        val box = UiKit.input(this, "Tab name (up to ${QuickActionTabs.MAX_NAME} letters)", value)
        box.filters = arrayOf<android.text.InputFilter>(android.text.InputFilter.LengthFilter(QuickActionTabs.MAX_NAME))
        val wrap = LinearLayout(this).apply {
            val p = UiKit.dp(this@QuickActionsEditActivity, 18)
            setPadding(p, p / 2, p, 0)
            addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        AlertDialog.Builder(this).setTitle(title).setView(wrap)
            .setPositiveButton("Save") { _, _ -> onOk(box.text.toString()) }
            .setNegativeButton("Cancel", null).show()
    }
}
