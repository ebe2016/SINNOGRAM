/*
 * File: ActivityInspectorActivity.kt
 * Purpose: AUD-01 (A083) – the "AI Activity Inspector" screen.
 * What it does: Lists the AI auto-reply attempts of the last 14 days (newest first, up to 300) with the chat, time,
 *               outcome (Sent / Draft written / Failed / Not sent / In progress) and, when something failed, "Failed at:"
 *               the exact step. Filters: All, Sent, Failed or held, Mistake found after sending; plus a search over chat
 *               names and texts. Tap an attempt to expand its steps in order (customer message, context, photo, Gemini,
 *               SVT knowledge, instructions, draft, validation, independent review, revisions, sending, post-send
 *               supervisor), each with ✓ / ✗ / – / ℹ / ○ (not built yet, with its requirement ID). Long texts open in full.
 *               Shows observable evidence only (no keys, no private model reasoning). "Clear the record" asks first.
 *               Opened from Settings → AI jobs and from 🔍 Search.
 * Created: 2026-12-15 (A083)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class ActivityInspectorActivity : Activity() {

    companion object {
        private const val EX_CHAT = "chat"
        fun open(ctx: Context, chat: String? = null) {
            val i = Intent(ctx, ActivityInspectorActivity::class.java)
            if (chat != null) i.putExtra(EX_CHAT, chat)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }

        const val F_ALL = "all"
        const val F_SENT = "sent"
        const val F_FAILED = "failed"
        const val F_MISTAKE = "mistake"

        // Pure filter (mirrored by tools/test_activity_inspector_a083.py)
        fun matches(t: ActivityTrace.Trace, filter: String, query: String, mistake: Boolean): Boolean {
            val f = when (filter) {
                F_SENT -> t.outcome == ActivityTrace.O_SENT || t.outcome == ActivityTrace.O_DRAFT
                F_FAILED -> t.outcome == ActivityTrace.O_FAILED || t.outcome == ActivityTrace.O_SKIPPED
                F_MISTAKE -> mistake
                else -> true
            }
            if (!f) return false
            val q = query.trim().lowercase()
            if (q.isEmpty()) return true
            return t.chat.lowercase().contains(q) || t.reply.lowercase().contains(q) ||
                t.steps.any { it.detail.lowercase().contains(q) || it.title.lowercase().contains(q) }
        }
    }

    private lateinit var prefs: Prefs
    private val io = Executors.newSingleThreadExecutor()
    private var filter = F_ALL
    private var query = ""
    private val open = HashSet<String>()
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        query = intent?.getStringExtra(EX_CHAT) ?: ""
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onDestroy() { io.shutdownNow(); super.onDestroy() }

    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun ts() = UiKit.textSize(this)
    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)

    // [P001] Header, filters, search, then the attempts
    private fun build() {
        val c = UiKit.screen(this, "AI Activity Inspector", onGear = null, onBack = { finish() }, showGear = false)
        val intro = UiKit.card(this)
        InfoMode.mark(intro, "aud_intro")
        intro.addView(muted("Every AI auto-reply attempt, step by step, so you can see exactly where it went wrong. " +
            "Kept on this phone for 14 days. Shows what was sent and used – never keys or the AI's private reasoning."))
        c.addView(intro)
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(F_ALL to "All", F_SENT to "Sent", F_FAILED to "Failed / held", F_MISTAKE to "Mistake found").forEach { (id, label) ->
            val b = UiKit.button(this, label, primary = filter == id) { filter = id; build() }
            InfoMode.mark(b, "aud_filter")
            chips.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(0, 0, dp(3), 0) })
        }
        c.addView(chips)
        val search = UiKit.input(this, "Search chat name or text", query)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, d: Int) {}
            override fun afterTextChanged(s: Editable?) { query = s?.toString() ?: ""; load() }
        })
        InfoMode.mark(search, "aud_search")
        c.addView(search)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(list)
        val clear = UiKit.button(this, "Clear the record", primary = false) {
            AlertDialog.Builder(this).setTitle("Clear the AI Activity Inspector?")
                .setMessage("All recorded attempts are deleted from this phone. Chats, replies and Reply review are not touched.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Clear") { _, _ -> ActivityTrace.clear(this); load() }.show()
        }
        InfoMode.mark(clear, "aud_clear")
        c.addView(clear)
        load()
    }

    // [P002] Read in the background (the file can be large), then draw
    private fun load() {
        val f = filter; val q = query
        io.execute {
            val traces = ActivityTrace.all(applicationContext).sortedByDescending { it.start }
            val sup = traces.associate { it.id to ActivityTrace.supervisorStep(applicationContext, it) }
            val shown = traces.filter { matches(it, f, q, sup[it.id]?.status == ActivityTrace.FAIL) }
            runOnUiThread { if (!isFinishing && !isDestroyed) draw(shown, sup, traces.size) }
        }
    }

    private fun draw(shown: List<ActivityTrace.Trace>, sup: Map<String, ActivityTrace.Step>, total: Int) {
        list.removeAllViews()
        if (total == 0) { list.addView(muted("No AI replies recorded yet. The record starts with this version.")); return }
        if (shown.isEmpty()) { list.addView(muted("Nothing matches.")); return }
        list.addView(muted("${shown.size} of $total attempts"))
        shown.take(150).forEach { t -> list.addView(card(t, sup[t.id])) }
    }

    private fun icon(status: String) = when (status) {
        ActivityTrace.OK -> "✓"
        ActivityTrace.FAIL -> "✗"
        ActivityTrace.SKIP -> "–"
        ActivityTrace.NOT_BUILT -> "○"
        else -> "ℹ"
    }

    private fun colour(status: String) = when (status) {
        ActivityTrace.OK -> UiKit.GREEN_DARK
        ActivityTrace.FAIL -> UiKit.RED
        else -> UiKit.MUTED
    }

    // [P003] One attempt: a summary line; tap to expand the steps
    private fun card(t: ActivityTrace.Trace, sv: ActivityTrace.Step?): LinearLayout {
        val steps = t.steps + listOfNotNull(sv)
        val failAt = steps.firstOrNull { it.status == ActivityTrace.FAIL }
        val card = UiKit.card(this, (if (failAt != null) "✗ " else "✓ ") + t.chat)
        InfoMode.mark(card, "aud_item")
        card.addView(UiKit.label(this, SleepSchedule.dateTime(t.start, prefs) + " · " + t.source + " · " +
            ActivityTrace.outcomeLabel(t.outcome) + (if (t.provider.isNotBlank()) " · " + AiClient.label(t.provider) else ""),
            0.85f, false, UiKit.MUTED))
        if (failAt != null) card.addView(UiKit.label(this, "Failed at: " + ActivityTrace.kindLabel(failAt.kind) + " – " + failAt.title,
            0.9f, true, UiKit.RED))
        else if (t.outcomeDetail.isNotBlank() && t.outcome != ActivityTrace.O_SENT)
            card.addView(UiKit.label(this, t.outcomeDetail, 0.9f, false, UiKit.MUTED))
        val expanded = t.id in open
        if (expanded) steps.forEach { s -> card.addView(stepRow(s)) }
        val toggle = UiKit.button(this, if (expanded) "Hide steps" else "Show ${steps.size} steps", primary = false) {
            if (!open.add(t.id)) open.remove(t.id)
            load()
        }
        card.addView(toggle)
        return card
    }

    private fun stepRow(s: ActivityTrace.Step): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(8), dp(6), dp(8), dp(6))
        background = GradientDrawable().apply { setColor(0xFFF6F8F9.toInt()); cornerRadius = dp(8).toFloat() }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { setMargins(0, dp(3), 0, dp(3)) }
        addView(TextView(context).apply {
            text = icon(s.status) + "  " + ActivityTrace.kindLabel(s.kind) + ": " + s.title
            setTextColor(colour(s.status)); typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, ts() - 1f)
        })
        if (s.detail.isNotBlank()) {
            val d = TextView(context).apply {
                text = if (s.detail.length > 280) s.detail.take(280) + "… (tap to read all)" else s.detail
                setTextColor(UiKit.INK); setTextSize(TypedValue.COMPLEX_UNIT_SP, ts() - 2f)
                setTextIsSelectable(s.detail.length <= 280)
            }
            if (s.detail.length > 280) d.setOnClickListener {
                AlertDialog.Builder(this@ActivityInspectorActivity).setTitle(ActivityTrace.kindLabel(s.kind))
                    .setMessage(s.detail).setPositiveButton("Close", null).show()
            }
            addView(d)
        }
        contentDescription = ActivityTrace.kindLabel(s.kind) + ", " + s.status + ": " + s.title
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        @Suppress("DEPRECATION") super.onBackPressed()
    }
}
