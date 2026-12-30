/*
 * File: PhotoReminderActivity.kt
 * Purpose: SIN-A28 (B18) – the settings of the photo reminder (screens 4 and 5 of the approved drawing ver004).
 * What it does: Remind me to unlock (on or off); When: when a photo arrives, the schedule, an extra repeat; Sound: phone locked, phone
 *               open, the voice, phone on silent; Try the sounds. Change the schedule: every 30 min, 1, 2 or 3 hours, or at times you
 *               choose, From and Until; nothing changes before Save. Opened from Settings › Photos and from Search.
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast

class PhotoReminderActivity : LookActivity() {

    companion object {
        fun open(ctx: Context) {
            val i = Intent(ctx, PhotoReminderActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
        val LOCK = listOf("both" to "Beep and voice", "beep" to "Beep", "voice" to "Voice", "none" to "No sound")
        val OPEN = listOf("deep" to "Deep sound", "beep" to "Beep", "none" to "No sound")
        val VOICE = listOf("sw" to "Kiswahili", "en" to "English")
        val SILENT = listOf("silent" to "Stay silent", "ring" to "Ring anyway")
    }

    private lateinit var prefs: Prefs
    private var changing = false
    // the schedule while it is being changed
    private var every = 60
    private var times: List<Int> = emptyList()
    private var from = "07:00"
    private var until = "22:00"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        savedInstanceState?.let {
            changing = it.getBoolean("changing"); every = it.getInt("every", 60); times = PhotoReminderRules.parseTimes(it.getString("times") ?: "")
            from = it.getString("from") ?: from; until = it.getString("until") ?: until
        }
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onSaveInstanceState(b: Bundle) {
        super.onSaveInstanceState(b)
        b.putBoolean("changing", changing); b.putInt("every", every); b.putString("times", PhotoReminderRules.timesText(times)); b.putString("from", from); b.putString("until", until)
    }

    override fun onResume() { super.onResume(); build() }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)
    private fun build() = if (changing) schedule() else main()
    private fun name(l: List<Pair<String, String>>, id: String) = l.firstOrNull { it.first == id }?.second ?: l.first().second

    // A line with its name on the left and what is chosen on the right; a press changes it
    private fun line(label: String, value: String, help: String, go: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        minimumHeight = UiKit.dp(context, 48); isClickable = true; isFocusable = true
        contentDescription = "$label: $value. Change"
        addView(UiKit.label(context, label), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(UiKit.label(context, "$value  ›", 1f, true, Look.brandText).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        InfoMode.mark(this, help)
        setOnClickListener { if (!InfoMode.on) go() }
    }

    private fun choose(title: String, l: List<Pair<String, String>>, now: String, pick: (String) -> Unit) {
        AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(l.map { it.second }.toTypedArray(), l.indexOfFirst { it.first == now }) { d, k -> d.dismiss(); pick(l[k].first); build() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun scheduleText(): String {
        val t = PhotoReminderRules.parseTimes(prefs.prTimes)
        return if (t.isEmpty()) "Every " + PhotoReminderRules.everyLabel(prefs.prEvery) else t.joinToString(" · ") { SleepSchedule.display(it, prefs) }
    }

    // [P001] The settings
    private fun main() {
        val c = UiKit.screen(this, "Photo reminder", onGear = null, onBack = { finish() }, showGear = false)

        val on = UiKit.card(this)
        val s = UiKit.switch(this, "Remind me to unlock", prefs.prOn) { v -> prefs.prOn = v; PhotoReminder.reschedule(this); build() }
        s.typeface = Look.bold
        InfoMode.mark(s, "pr_on")
        on.addView(s)
        on.addView(muted("Only when a photo is waiting. No photo, no sound."))
        if (WaAccessibilityService.instance == null)
            on.addView(UiKit.label(this, "⚠ SINNO accessibility is off. Without it SINNOGRAM cannot open the chat.", 0.9f, true, UiKit.RED))
        c.addView(on)
        if (!prefs.prOn) return

        val w = UiKit.card(this, "When")
        val a = UiKit.switch(this, "When a photo arrives", prefs.prArrive) { v -> prefs.prArrive = v }
        InfoMode.mark(a, "pr_arrive")
        w.addView(a)
        w.addView(line("Schedule", scheduleText(), "pr_schedule") {
            every = prefs.prEvery; times = PhotoReminderRules.parseTimes(prefs.prTimes); from = prefs.prFrom; until = prefs.prUntil
            changing = true; build()
        })
        val rep = listOf("no" to "Off", "yes" to "Every ${PhotoReminderRules.REPEAT_MIN} min, ${PhotoReminderRules.MAX_REPEATS} times")
        w.addView(line("Extra repeat", name(rep, if (prefs.prRepeat) "yes" else "no"), "pr_repeat") {
            choose("Extra repeat", rep, if (prefs.prRepeat) "yes" else "no") { prefs.prRepeat = it == "yes" }
        })
        c.addView(w)

        val so = UiKit.card(this, "Sound")
        so.addView(line("Phone locked", name(LOCK, prefs.prLock), "pr_lock") { choose("Phone locked", LOCK, prefs.prLock) { prefs.prLock = it } })
        so.addView(line("Phone open", name(OPEN, prefs.prOpen), "pr_open") { choose("Phone open", OPEN, prefs.prOpen) { prefs.prOpen = it } })
        so.addView(line("Voice", name(VOICE, prefs.prVoice), "pr_voice") { choose("Voice", VOICE, prefs.prVoice) { prefs.prVoice = it } })
        so.addView(line("Phone on silent", name(SILENT, prefs.prSilent), "pr_silent") { choose("Phone on silent", SILENT, prefs.prSilent) { prefs.prSilent = it } })
        c.addView(so)

        val t = UiKit.button(this, "Try the sounds", primary = false) { tryThem() }
        InfoMode.mark(t, "pr_try")
        c.addView(t)
    }

    // First as if locked, then as if open
    private fun tryThem() {
        val sw = prefs.prVoice == "sw"; val loud = prefs.prSilent == "ring"
        val a = PhotoReminderRules.sound(true, prefs.prLock, prefs.prOpen, false, true, false, false)
        val b = PhotoReminderRules.sound(false, prefs.prLock, prefs.prOpen, false, true, false, false)
        Toast.makeText(this, "Phone locked", Toast.LENGTH_SHORT).show()
        PhotoSound.play(applicationContext, a, 3, sw, loud)
        val spoken = a == PhotoReminderRules.Sound.VOICE || a == PhotoReminderRules.Sound.BEEP_VOICE
        Handler(Looper.getMainLooper()).postDelayed({
            if (isFinishing || isDestroyed) return@postDelayed
            PhotoSound.quiet()
            Toast.makeText(this, "Phone open", Toast.LENGTH_SHORT).show()
            PhotoSound.play(applicationContext, b, 3, sw, loud)
        }, if (spoken) 7_500L else 2_200L)
    }

    // [P002] Change the schedule
    private fun schedule() {
        val c = UiKit.screen(this, "Change the schedule", onGear = null, onBack = { changing = false; build() }, showGear = false)

        val e = UiKit.card(this, "Every")
        InfoMode.mark(e, "pr_every")
        PhotoReminderRules.EVERY.chunked(2).forEach { two ->
            val r = LinearLayout(this)
            two.forEachIndexed { k, m ->
                val on = times.isEmpty() && every == m
                r.addView(UiKit.button(this, (if (on) "✓ " else "") + PhotoReminderRules.everyLabel(m), primary = on) { every = m; times = emptyList(); build() },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (k > 0) leftMargin = UiKit.dp(this@PhotoReminderActivity, 8); topMargin = UiKit.dp(this@PhotoReminderActivity, 8) })
            }
            e.addView(r)
        }
        c.addView(e)

        val t = UiKit.card(this, "Or at times I choose")
        InfoMode.mark(t, "pr_times")
        t.addView(muted(if (times.isEmpty()) "Add as many times as you want." else "It rings at these times. Press a time to take it away."))
        times.forEach { m -> t.addView(UiKit.button(this, SleepSchedule.display(m, prefs) + "   ✕") { times = times - m; build() }.apply { contentDescription = "Take away " + SleepSchedule.display(m, prefs) }) }
        t.addView(UiKit.button(this, "+ Add a time", primary = false) { time(10 * 60) { times = (times + it).distinct().sorted(); build() } })
        c.addView(t)

        val d = UiKit.card(this)
        d.addView(line("From", SleepSchedule.display(from, prefs), "pr_from") { time(SleepSchedule.minutes(from)) { from = SleepSchedule.format(it); build() } })
        d.addView(line("Until", SleepSchedule.display(until, prefs), "pr_until") { time(SleepSchedule.minutes(until)) { until = SleepSchedule.format(it); build() } })
        d.addView(muted(if (times.isEmpty()) "Outside these hours nothing rings." else "Outside these hours an arriving photo does not ring. The times you chose always ring."))
        c.addView(d)

        c.addView(UiKit.button(this, "Save") {
            prefs.prEvery = every; prefs.prTimes = PhotoReminderRules.timesText(times); prefs.prFrom = from; prefs.prUntil = until
            PhotoReminder.reschedule(this)
            changing = false; build()
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        })
    }

    private fun time(m: Int, done: (Int) -> Unit) =
        TimePickerDialog(this, { _, h, mi -> done(h * 60 + mi) }, m / 60, m % 60, SleepSchedule.use24h(prefs)).show()

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        if (changing) { changing = false; build(); return }
        @Suppress("DEPRECATION") super.onBackPressed()
    }
}
