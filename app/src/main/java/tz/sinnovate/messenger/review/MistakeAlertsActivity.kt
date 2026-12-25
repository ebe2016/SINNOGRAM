/*
 * File: MistakeAlertsActivity.kt
 * Purpose: NTF-01 / NTF-02 (A082) – the "Mistake alerts" settings screen.
 * What it does: Shows what Android allows now (notifications off, channel blocked, Do Not Disturb, alert quiet hours)
 *               with a button to Android's own settings for the "AI mistakes" notifications, and lets you choose:
 *               Sound (on by default; off = mute), which sound (Android's picker), Vibration, Pop-up (heads-up),
 *               Alert quiet hours (start / end; silent alerts in that window, still on the 🔔 bell), Reminders while a
 *               material mistake stays open (off / 15 / 30 / 60 minutes, at most 6), and "Send a test alert".
 *               Each change applies to the next alert (MistakeAlerts makes the matching Android channel).
 *               Opened from Settings → AI jobs → Mistake alerts and from 🔍 Search.
 * Created: 2026-12-15 (A082)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast

class MistakeAlertsActivity : LookActivity() {

    companion object {
        private const val PICK_SOUND = 7820
        fun open(ctx: Context) {
            val i = Intent(ctx, MistakeAlertsActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onResume() { super.onResume(); build() }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)

    private fun soundName(): String {
        if (!prefs.maSound) return "Muted"
        val uri = prefs.maSoundUri.takeIf { it.isNotBlank() } ?: return "Android's default notification sound"
        return try { RingtoneManager.getRingtone(this, Uri.parse(uri))?.getTitle(this) ?: "Chosen sound" } catch (_: Exception) { "Chosen sound" }
    }

    // [P001] Status, then the controls
    private fun build() {
        val c = UiKit.screen(this, "Mistake alerts", onGear = null, onBack = { finish() }, showGear = false)
        val intro = UiKit.card(this, "When a material AI mistake is found", "🔔")
        InfoMode.mark(intro, "ma_intro")
        intro.addView(UiKit.label(this, "Reply review (Claude) checks sent AI replies every hour. A material mistake (wrong price, " +
            "date, payment detail …) alerts you at once: sound, vibration and a pop-up, plus the 🔔 bell counter. " +
            "Tapping the alert opens that mistake. Nothing is sent to the customer automatically."))
        val st = MistakeAlerts.status(this)
        if (st.isEmpty()) intro.addView(UiKit.label(this, "✓ Android allows these alerts now.", 0.9f, true, UiKit.GREEN_DARK))
        else st.forEach { intro.addView(UiKit.label(this, "⚠ $it", 0.9f, true, UiKit.RED)) }
        val sys = UiKit.button(this, "Android settings for these alerts", primary = false) { MistakeAlerts.openChannelSettings(this) }
        InfoMode.mark(sys, "ma_android")
        intro.addView(sys)
        c.addView(intro)

        val sound = UiKit.card(this, "Sound and pop-up")
        val s1 = UiKit.switch(this, "Play a sound (off = mute)", prefs.maSound) { on -> prefs.maSound = on; build() }
        InfoMode.mark(s1, "ma_sound")
        sound.addView(s1)
        sound.addView(muted("Sound: " + soundName()))
        val pick = UiKit.button(this, "Choose the sound…", primary = false) { pickSound() }
        pick.isEnabled = prefs.maSound
        InfoMode.mark(pick, "ma_sound_pick")
        sound.addView(pick)
        val v = UiKit.switch(this, "Vibrate", prefs.maVibrate) { on -> prefs.maVibrate = on }
        InfoMode.mark(v, "ma_vibrate")
        sound.addView(v)
        val p = UiKit.switch(this, "Pop-up on screen (heads-up)", prefs.maPopup) { on -> prefs.maPopup = on }
        InfoMode.mark(p, "ma_popup")
        sound.addView(p)
        sound.addView(muted("The lock screen shows only \"An AI mistake needs review\" – no names or message text."))
        c.addView(sound)

        val quiet = UiKit.card(this, "Alert quiet hours")
        InfoMode.mark(quiet, "ma_quiet")
        val q = UiKit.switch(this, "Silent alerts during these hours", prefs.maQuietOn) { on -> prefs.maQuietOn = on; build() }
        quiet.addView(q)
        quiet.addView(muted("From ${prefs.maQuietStart} to ${prefs.maQuietEnd}. Mistakes still go on the 🔔 bell."))
        quiet.addView(UiKit.button(this, "From ${prefs.maQuietStart}…", primary = false) {
            time(prefs.maQuietStart) { prefs.maQuietStart = it; build() }
        })
        quiet.addView(UiKit.button(this, "Until ${prefs.maQuietEnd}…", primary = false) {
            time(prefs.maQuietEnd) { prefs.maQuietEnd = it; build() }
        })
        c.addView(quiet)

        val rem = UiKit.card(this, "Reminders")
        InfoMode.mark(rem, "ma_remind")
        rem.addView(UiKit.dropdown(this, MistakeAlerts.REMIND_CHOICES.map {
            it.toString() to (if (it == 0) "No reminders" else "Remind every $it minutes while a mistake is open")
        }, prefs.maRemindMin.toString()) { prefs.maRemindMin = it.toInt(); MistakeAlerts.scheduleReminder(this, prefs) })
        rem.addView(muted("At most ${MistakeAlerts.MAX_REMINDERS} reminders, and they stop when you dismiss the mistake on the 🔔 bell."))
        c.addView(rem)

        val test = UiKit.button(this, "Send a test alert") {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7821)
                return@button
            }
            val ok = MistakeAlerts.test(this)
            Toast.makeText(this, if (ok) "Test alert sent" else "Android did not allow the alert – see the status above",
                Toast.LENGTH_LONG).show()
            build()
        }
        InfoMode.mark(test, "ma_test")
        c.addView(test)
    }

    private fun time(cur: String, done: (String) -> Unit) {
        val m = MistakeAlerts.parseHm(cur) ?: 0
        TimePickerDialog(this, { _, h, mi -> done(String.format("%02d:%02d", h, mi)) }, m / 60, m % 60, true).show()
    }

    private fun pickSound() {
        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Sound for AI mistake alerts")
        prefs.maSoundUri.takeIf { it.isNotBlank() }?.let { i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it)) }
        try { @Suppress("DEPRECATION") startActivityForResult(i, PICK_SOUND) } catch (_: Exception) {
            Toast.makeText(this, "No sound picker on this phone", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_SOUND || resultCode != RESULT_OK || data == null) return
        @Suppress("DEPRECATION")
        val uri: Uri? = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        prefs.maSoundUri = if (uri == null || uri == android.provider.Settings.System.DEFAULT_NOTIFICATION_URI) "" else uri.toString()
        build()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        @Suppress("DEPRECATION") super.onBackPressed()
    }
}
