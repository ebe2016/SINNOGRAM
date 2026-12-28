/*
 * File: MessageLogActivity.kt
 * Purpose: The Message log screen (SIN-A15), as approved by Ismail on 28 Dec 2026 (SINNOGRAM_NEEDS_YOU_DESIGN_ver002, screens 2 and 4).
 * What it does: Opens with the fingerprint or the phone's PIN, shows every kept message newest first, searches any word, name or
 *               date, shows the deleted ones on their own, and has the settings: keep messages, fingerprint, and for how long.
 *               It asks again after a minute away. It never sends anything.
 * Created: 2026-12-28 (B10)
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
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import java.util.concurrent.Executors

class MessageLogActivity : LookActivity() {

    companion object {
        private const val AWAY_MS = 60_000L
        fun open(ctx: Context) {
            val i = Intent(ctx, MessageLogActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private lateinit var prefs: Prefs
    private val io = Executors.newSingleThreadExecutor()
    private var unlocked = false
    private var asking = false
    private var leftAt = 0L
    private var why = ""
    private var deletedOnly = false
    private var words = ""
    private var setup = false
    private var turn = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onResume() {
        super.onResume()
        if (unlocked && leftAt > 0L && System.currentTimeMillis() - leftAt > AWAY_MS) unlocked = false
        leftAt = 0L
        build()
        if (!open() && why.isEmpty()) ask()
    }

    override fun onStop() { super.onStop(); leftAt = System.currentTimeMillis() }
    override fun onDestroy() { io.shutdown(); super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        OwnerCheck.onResult(requestCode, resultCode)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (InfoMode.consumeBack()) return; finish() }

    // A phone without a screen lock cannot ask; the screen says so
    private fun open() = unlocked || !prefs.mlLock || !OwnerCheck.secure(this)

    private fun ask() {
        if (asking) return
        asking = true
        OwnerCheck.confirm(this, "Open the message log") { ok, error ->
            asking = false; unlocked = ok; why = if (ok) "" else error ?: "Not confirmed"
            if (!isDestroyed) build()
        }
    }

    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun words(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false) = ProjectsUi.words(this, s, d, color, bold)
    private fun put(c: LinearLayout, v: View) = c.addView(v, ProjectsUi.wide(0, dp(12)))
    private fun small(c: LinearLayout, s: String) = c.addView(words(s, -1f, Look.sub), ProjectsUi.wide(0, dp(12)))

    private fun choice(label: String, on: Boolean, tap: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; minHeight = dp(48)
        typeface = if (on) Look.bold else Look.regular
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, UiKit.textSize(this@MessageLogActivity) * 0.92f)
        setTextColor(if (on) 0xFFFFFFFF.toInt() else Look.ink)
        background = Look.box(this@MessageLogActivity, if (on) Look.fill else Look.neutral, 12)
        setPadding(dp(4), dp(8), dp(4), dp(8))
        isSelected = on; isFocusable = true
        contentDescription = label + if (on) ", chosen" else ""
        setOnClickListener { if (!InfoMode.on && !on) tap() }
    }

    private fun choices(vararg v: View): LinearLayout = ProjectsUi.rowOf(this).apply {
        v.forEachIndexed { i, b -> addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) leftMargin = dp(6) }) }
    }

    private fun build() {
        val c = UiKit.screen(this, "Message log", onGear = null, onBack = { finish() }, showGear = false)
        if (!open()) {
            val p = ProjectsUi.panel(this)
            p.addView(words("The message log is locked", 0f, bold = true))
            p.addView(words(why.ifBlank { "Use your fingerprint or the phone's PIN." }, -1f, Look.sub), ProjectsUi.wide(dp(4), dp(10)))
            p.addView(ProjectsUi.action(this, "Open the log") { why = ""; ask() })
            put(c, p)
            return
        }
        // [P001] All / Deleted / Settings, then the search
        val (_, gone) = MessageLog.counts(this)
        val all = choice("All", !setup && !deletedOnly) { setup = false; deletedOnly = false; build() }
        val del = choice("Deleted $gone", !setup && deletedOnly) { setup = false; deletedOnly = true; build() }
        InfoMode.mark(del, "ml_deleted")
        put(c, choices(all, del, choice("Settings", setup) { setup = true; build() }))
        if (setup) { turn++; settings(c); return }
        val found = ProjectsUi.column(this)
        val box = UiKit.searchBox(this, "Any word, name or date", words) { words = it; show(found) }
        InfoMode.mark(box, "ml_search")
        c.addView(box, ProjectsUi.wide(0, dp(12)))
        c.addView(found)
        show(found)
    }

    private fun show(found: LinearLayout) {
        val mine = ++turn
        val q = words; val only = deletedOnly
        if (io.isShutdown) return
        io.execute {
            val rows = MessageLog.find(this, q, only)
            runOnUiThread {
                if (isDestroyed || mine != turn) return@runOnUiThread
                found.removeAllViews()
                if (rows.isEmpty()) small(found, when {
                    q.isNotBlank() -> "Nothing found."
                    only -> "No deleted message yet."
                    !prefs.mlOn -> "Messages are not being kept. Switch it on under Settings."
                    else -> "No message yet. New messages appear here as they arrive."
                })
                rows.forEach { m ->
                    val p = ProjectsUi.panel(this)
                    p.addView(words(m.chat, 0f, bold = true))
                    p.addView(words((if (m.sender != m.chat && m.sender.isNotBlank()) m.sender + ", " else "") + SleepSchedule.dateTime(m.time, prefs), -1.5f, Look.sub), ProjectsUi.wide(0, dp(6)))
                    p.addView(words(m.text).apply { setTextIsSelectable(true) })
                    if (m.deletedAt > 0L) p.addView(words("Deleted, seen ${SleepSchedule.dateTime(m.deletedAt, prefs)}", -1f, Look.badText, true), ProjectsUi.wide(dp(6), 0))
                    put(found, p)
                }
                if (rows.size >= 100) small(found, "The newest 100. Search to find an older one.")
            }
        }
    }

    // [P002] the settings
    private fun settings(c: LinearLayout) {
        val p = ProjectsUi.panel(this)
        fun row(title: String, sub: String, help: String, on: Boolean, change: (Boolean) -> Unit) {
            val r = ProjectsUi.rowOf(this)
            r.addView(ProjectsUi.column(this).apply { addView(words(title, 0f, bold = true)); addView(words(sub, -1.5f, Look.sub)) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val s = Switch(this).apply { isChecked = on; contentDescription = title; minHeight = dp(48); setOnCheckedChangeListener { _, v -> change(v); c.post { build() } } }
            InfoMode.mark(s, help)
            r.addView(s)
            p.addView(r)
        }
        row("Keep every message", "In full, on this phone only", "ml_keep", prefs.mlOn) { prefs.mlOn = it }
        p.addView(ProjectsUi.hair(this))
        row("Open with fingerprint", if (OwnerCheck.secure(this)) "Or the phone's PIN" else "Set a screen lock on this phone first", "ml_lock", prefs.mlLock) { prefs.mlLock = it; if (it) unlocked = true }
        p.addView(ProjectsUi.hair(this))
        p.addView(words("Keep messages for", 0f, bold = true), ProjectsUi.wide(dp(10), dp(6)))
        val days = choices(*MessageLogRules.KEEP_DAYS.map { d -> choice(if (d == 365) "1 year" else "$d days", prefs.mlDays == d) { setDays(d) } }.toTypedArray<View>())
        InfoMode.mark(days, "ml_days")
        p.addView(days)
        put(c, p)
        val k = ProjectsUi.panel(this)
        k.addView(words("What it cannot catch", 0f, bold = true))
        k.addView(words("Messages that arrive while the phone or SINNOGRAM is off, in muted or archived chats, or while that chat is open on the screen. Deleted photos and voice notes: only that something was sent.", -1f, Look.sub), ProjectsUi.wide(dp(4), 0))
        put(c, k)
    }

    private fun setDays(d: Int) {
        fun save() { prefs.mlDays = d; MessageLog.trimSoon(this); build() }
        if (d >= prefs.mlDays) { save(); return }
        AlertDialog.Builder(this).setTitle("Keep messages for $d days?")
            .setMessage("Messages older than $d days are removed from this phone and cannot be brought back.")
            .setPositiveButton("Yes, $d days") { _, _ -> save() }.setNegativeButton("Cancel", null).show()
    }
}
