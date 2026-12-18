/*
 * File: MistakeAlerts.kt
 * Purpose: NTF-01 / NTF-02 (A082) – audible, vibrating heads-up alerts for material AI mistakes, with controls.
 * What it does: - notifyFinding(): a material finding from Reply review (A060) is posted on a dedicated
 *                 high-importance channel: sound (Android's default notification sound, or one you choose),
 *                 vibration and a heads-up pop-up by default. The finding also stays on the 🔔 bell (counter) and the
 *                 notification opens that same finding (deep link). No full-screen intent, nothing is ever sent to a
 *                 customer from here. On the lock screen only "SINNOGRAM: an AI mistake needs review" shows
 *                 (customer name and text are hidden).
 *               - Controls (Prefs, MistakeAlertsActivity): sound on / mute, sound choice, vibration, pop-up, quiet
 *                 hours (during them the alert is silent but still on the bell), reminders every 15 / 30 / 60 min while
 *                 a material finding is still open (at most 6 per finding batch), and a test notification.
 *               - Android keeps a channel's sound / vibration / importance fixed after it is created, so each set of
 *                 choices gets its own channel id (channelId()); older SINNOGRAM mistake channels are deleted. The
 *                 user's own Android settings for the channel and Do Not Disturb are always respected (status()).
 *               Pure rules (channelId, inQuiet, shouldRemind) are mirrored by tools/test_mistake_alerts_a082.py.
 * Created: 2026-12-15 (A082)
 */
package tz.sinnovate.messenger

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

object MistakeAlerts {
    const val PREFIX = "ai_mistakes_"
    const val QUIET_CHANNEL = "ai_mistakes_quiet"
    const val REMINDER_WORK = "mistake_alert_reminder"
    const val MAX_REMINDERS = 6
    private const val REMINDER_ID = 7590
    private const val TEST_ID = 7591
    val REMIND_CHOICES = listOf(0, 15, 30, 60)
    val VIBRATION = longArrayOf(0, 400, 200, 400, 200, 600)

    // ---------------- pure rules ----------------

    // One channel per set of choices (Android fixes sound / vibration / importance when a channel is created)
    fun channelId(sound: Boolean, soundUri: String, vibrate: Boolean, popup: Boolean): String {
        val key = "s" + (if (sound) 1 else 0) + "v" + (if (vibrate) 1 else 0) + "p" + (if (popup) 1 else 0) +
            "u" + Integer.toHexString(soundUri.hashCode())
        return PREFIX + key
    }

    // Quiet hours as minutes after midnight; a window may cross midnight (22:00–06:00). start == end = off.
    fun inQuiet(nowMin: Int, startMin: Int, endMin: Int): Boolean = when {
        startMin == endMin -> false
        startMin < endMin -> nowMin in startMin until endMin
        else -> nowMin >= startMin || nowMin < endMin
    }

    fun parseHm(s: String): Int? {
        val m = Regex("^(\\d{1,2}):(\\d{2})$").find(s.trim()) ?: return null
        val h = m.groupValues[1].toInt(); val mi = m.groupValues[2].toInt()
        return if (h in 0..23 && mi in 0..59) h * 60 + mi else null
    }

    fun shouldRemind(openFindings: Int, remindersSent: Int, everyMin: Int): Boolean =
        openFindings > 0 && everyMin > 0 && remindersSent < MAX_REMINDERS

    // ---------------- channels ----------------

    private fun nm(ctx: Context) = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun quietNow(prefs: Prefs): Boolean {
        if (!prefs.maQuietOn) return false
        val c = Calendar.getInstance()
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return inQuiet(now, parseHm(prefs.maQuietStart) ?: return false, parseHm(prefs.maQuietEnd) ?: return false)
    }

    // [P001] The channel for the current choices (and quiet hours); old mistake channels are removed
    fun channel(ctx: Context, prefs: Prefs = Prefs(ctx)): String {
        val nm = nm(ctx)
        if (quietNow(prefs)) {
            if (nm.getNotificationChannel(QUIET_CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(QUIET_CHANNEL, "AI mistakes (quiet hours)",
                    NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Material AI mistakes found during your alert quiet hours: no sound, no pop-up"
                    setSound(null, null); enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                })
            }
            return QUIET_CHANNEL
        }
        val id = channelId(prefs.maSound, prefs.maSoundUri, prefs.maVibrate, prefs.maPopup)
        if (nm.getNotificationChannel(id) == null) {
            nm.notificationChannels.filter { it.id.startsWith(PREFIX) && it.id != QUIET_CHANNEL && it.id != id }
                .forEach { try { nm.deleteNotificationChannel(it.id) } catch (_: Exception) { } }
            val ch = NotificationChannel(id, "AI mistakes",
                if (prefs.maPopup) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A material mistake in an AI reply: sound, vibration and pop-up so you can correct it quickly"
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                if (prefs.maSound) {
                    val uri = prefs.maSoundUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                        ?: Settings.System.DEFAULT_NOTIFICATION_URI
                    setSound(uri, AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                } else setSound(null, null)
                enableVibration(prefs.maVibrate)
                if (prefs.maVibrate) vibrationPattern = VIBRATION
                enableLights(true)
            }
            nm.createNotificationChannel(ch)
        }
        return id
    }

    // ---------------- posting ----------------

    // [P002] One alert. extra/value = the deep link (MainActivity opens that finding on the bell).
    fun post(ctx: Context, id: Int, title: String, text: String, extra: String?, value: String?): Boolean {
        return try {
            val prefs = Prefs(ctx)
            val ch = channel(ctx, prefs)
            if (!NotifyPrompt.canPost(ctx, ch)) return false
            val i = Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (extra != null && value != null) i.putExtra(extra, value)
            val pi = PendingIntent.getActivity(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val pub = Notification.Builder(ctx, ch)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("SINNOGRAM")
                .setContentText("An AI mistake needs review")
                .build()
            val n = Notification.Builder(ctx, ch)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setCategory(Notification.CATEGORY_ERROR)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(pub)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setNumber(ReplyReview.bellCount(ctx))
                .build()
            nm(ctx).notify(id, n)
            true
        } catch (_: Exception) { false }
    }

    // [P003] A material finding: alert now and start the reminders
    fun notifyFinding(ctx: Context, id: Int, title: String, text: String, extra: String, value: String) {
        post(ctx, id, title, text, extra, value)
        val prefs = Prefs(ctx)
        prefs.maRemindersSent = 0
        scheduleReminder(ctx, prefs)
    }

    fun test(ctx: Context): Boolean =
        post(ctx, TEST_ID, "⚠ Test: material AI mistake",
            "This is how a material AI mistake alert looks and sounds. Tapping it opens the 🔔 list. Nothing was sent to anyone.",
            null, null)

    fun scheduleReminder(ctx: Context, prefs: Prefs = Prefs(ctx)) {
        val every = prefs.maRemindMin
        val wm = WorkManager.getInstance(ctx.applicationContext)
        if (every <= 0) { wm.cancelUniqueWork(REMINDER_WORK); return }
        wm.enqueueUniqueWork(REMINDER_WORK, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<MistakeReminderWorker>().setInitialDelay(every.toLong(), TimeUnit.MINUTES).build())
    }

    // [P004] Called by the reminder worker
    fun remindIfOpen(ctx: Context) {
        val prefs = Prefs(ctx)
        val open = try { ReplyReview.openFindings(ctx).size } catch (_: Exception) { 0 }
        if (!shouldRemind(open, prefs.maRemindersSent, prefs.maRemindMin)) return
        prefs.maRemindersSent = prefs.maRemindersSent + 1
        post(ctx, REMINDER_ID, "⚠ $open material AI mistake" + (if (open == 1) "" else "s") + " still open",
            "Open the 🔔 list to review " + (if (open == 1) "it" else "them") + " and correct the customer if needed.",
            null, null)
        scheduleReminder(ctx, prefs)
    }

    // ---------------- status for the settings screen ----------------

    // Plain words about what Android allows right now (permission, channel, Do Not Disturb)
    fun status(ctx: Context): List<String> {
        val out = mutableListOf<String>()
        val nm = nm(ctx)
        if (!nm.areNotificationsEnabled()) out.add("Notifications for SINNOGRAM are off in Android – alerts cannot show.")
        else {
            val id = channel(ctx)
            val ch = nm.getNotificationChannel(id)
            if (ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE)
                out.add("The \"AI mistakes\" notifications are blocked in Android settings.")
            else if (ch != null && ch.importance < NotificationManager.IMPORTANCE_HIGH && Prefs(ctx).maPopup && id != QUIET_CHANNEL)
                out.add("Android shows these alerts without a pop-up (changed in Android settings).")
        }
        if (nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL)
            out.add("Do Not Disturb is on: Android may silence or hide the alert.")
        if (quietNow(Prefs(ctx))) out.add("Alert quiet hours now: alerts are silent until they end (still on the 🔔 bell).")
        return out
    }

    fun openChannelSettings(ctx: Context) {
        val i = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, channel(ctx))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(i) } catch (_: Exception) {
            try {
                ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) { }
        }
    }
}

// Re-alerts while a material finding stays open (MistakeAlerts.remindIfOpen)
class MistakeReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        try { MistakeAlerts.remindIfOpen(applicationContext) } catch (_: Exception) { }
        return Result.success()
    }
}
