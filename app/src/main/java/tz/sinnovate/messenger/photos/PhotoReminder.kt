/*
 * File: PhotoReminder.kt
 * Purpose: SIN-A28 (B18) – reminds you to unlock the phone when a customer's photo could not be read (approved drawing
 *          SINNOGRAM_PHOTO_REMINDER_ver004, 30 Dec 2026).
 * What it does:
 *   - Keeps the list of chats whose photo WhatsApp has not saved. The list holds the chat and how many photos, never a picture.
 *   - Rings when such a photo arrives and then on the schedule (every hour by default) until the photo is read. No photo, no sound.
 *     Locked: a beep and a voice. Open: a deep sound, then the bar of PhotoReader. No sound in Quiet hours, Sleep, during a call,
 *     outside From–Until, or while the phone is on silent (unless "Ring anyway" was chosen).
 *   - The notification says only how many photos wait, with Unlock and Later. Later and Not now keep silent until the next time.
 *   - Unlocking the phone starts the reading (after five seconds in which you can say Not now). Android does not let an app
 *     unlock a phone, so the person always does that.
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object PhotoReminder {
    const val CHANNEL = "photo_reminder"
    const val ACTION_TICK = "tz.sinnovate.messenger.PHOTO_TICK"
    const val ACTION_LATER = "tz.sinnovate.messenger.PHOTO_LATER"
    private const val NOTE_ID = 7640
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())
    private var listening = false

    // ---------------- the list ----------------

    fun list(ctx: Context): List<PhotoReminderRules.Item> = synchronized(lock) {
        try {
            val a = JSONArray(Prefs(ctx).prQueue.ifBlank { "[]" })
            (0 until a.length()).map { a.getJSONObject(it) }.map {
                PhotoReminderRules.Item(it.getString("k"), it.getString("n"), it.optString("p"), it.optBoolean("g"), it.optLong("t"), it.optInt("c", 1), it.optInt("x"))
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun save(ctx: Context, l: List<PhotoReminderRules.Item>) {
        val a = JSONArray()
        l.takeLast(50).forEach { a.put(JSONObject().put("k", it.key).put("n", it.name).put("p", it.pkg).put("g", it.group).put("t", it.time).put("c", it.count).put("x", it.tries)) }
        Prefs(ctx).prQueue = a.toString()
    }

    // A chat you answered or marked as handled yourself no longer needs its photo read
    private fun prune(ctx: Context): List<PhotoReminderRules.Item> = synchronized(lock) {
        val store = ChatStore(ctx)
        val all = list(ctx)
        val keep = all.filter { i ->
            val c = store.chat(i.key) ?: return@filter true
            !(c.pending.isEmpty() && c.repliedAt > i.time && (c.reason.isBlank() || c.reason == "replied by you"))
        }
        if (keep.size != all.size) save(ctx, keep)
        keep
    }

    // [P001] Called when a photo could not be read (any thread)
    fun note(ctx: Context, key: String, name: String, pkg: String, group: Boolean, time: Long, count: Int) {
        val app = ctx.applicationContext
        if (!Prefs(app).prOn) return
        val fresh = synchronized(lock) {
            val l = list(app)
            val n = PhotoReminderRules.isNew(l, key, time)
            save(app, PhotoReminderRules.add(l, PhotoReminderRules.Item(key, name, pkg, group, time, count.coerceAtLeast(1))))
            n
        }
        if (fresh) main.post { arrived(app) }
    }

    fun drop(ctx: Context, key: String) {
        val app = ctx.applicationContext
        val left = synchronized(lock) {
            val l = list(app)
            if (l.none { it.key == key }) return
            l.filter { it.key != key }.also { save(app, it) }
        }
        main.post { if (left.isEmpty()) clear(app) else show(app, left, "") }
    }

    // The photo could not be read this time either; after three tries it is given up and stays under Needs attention
    fun failed(ctx: Context, item: PhotoReminderRules.Item, why: String) = synchronized(lock) {
        val gone = item.tries + 1 >= PhotoReminderRules.MAX_TRIES
        save(ctx, list(ctx).mapNotNull { if (it.key != item.key || it.time != item.time) it else if (gone) null else it.copy(tries = it.tries + 1) })
        val prefs = Prefs(ctx)
        prefs.photoStatusFix = ImageUtil.FIX_AUTODOWNLOAD
        prefs.photoStatusPkg = item.pkg
        prefs.photoStatusLine = "Photo not read: $why" + if (gone) " Tried ${PhotoReminderRules.MAX_TRIES} times." else " It is tried again at the next reminder."
        ChatStore(ctx).log(item.name, "INFO", "Photo reminder: $why")
    }

    // ---------------- when ----------------

    private fun nowMin(): Int = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
    private fun sleeping(p: Prefs) = SleepSchedule.skipNote(p) != null || SleepSchedule.inQuietHours(p)
    private fun inDay(p: Prefs) = PhotoReminderRules.inWindow(nowMin(), SleepSchedule.minutes(p.prFrom), SleepSchedule.minutes(p.prUntil))

    fun locked(ctx: Context): Boolean =
        (ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked ||
            !(ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive

    fun inCall(ctx: Context): Boolean = try {
        (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode != AudioManager.MODE_NORMAL
    } catch (_: Exception) { false }

    private fun phoneSilent(ctx: Context): Boolean = try {
        val dnd = (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter
        (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            (dnd != NotificationManager.INTERRUPTION_FILTER_ALL && dnd != NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
    } catch (_: Exception) { false }

    fun nextAt(ctx: Context, now: Long = System.currentTimeMillis()): Long {
        val p = Prefs(ctx)
        val since = if (p.prLastRing in 1..now) ((now - p.prLastRing) / 60_000L).coerceAtMost(PhotoReminderRules.DAY.toLong()).toInt() else 0
        return now + PhotoReminderRules.nextIn(nowMin(), since, p.prEvery, PhotoReminderRules.parseTimes(p.prTimes),
            SleepSchedule.minutes(p.prFrom), SleepSchedule.minutes(p.prUntil)) * 60_000L
    }

    private fun alarmIntent(ctx: Context) = PendingIntent.getBroadcast(ctx, 7641,
        Intent(ctx, PhotoReminderReceiver::class.java).setAction(ACTION_TICK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun arm(ctx: Context, at: Long) {
        try { (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(ctx)) } catch (_: Exception) { }
    }

    // The settings changed, or the app started again
    fun reschedule(ctx: Context) {
        val app = ctx.applicationContext
        if (!Prefs(app).prOn || list(app).isEmpty()) { clear(app); return }
        arm(app, nextAt(app))
    }

    private fun clear(ctx: Context) {
        try { (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmIntent(ctx)) } catch (_: Exception) { }
        try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTE_ID) } catch (_: Exception) { }
    }

    // [P002] App start: listen for the unlock (Android gives it only to a running app)
    fun start(ctx: Context) {
        val app = ctx.applicationContext
        if (!listening) try {
            val r = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) { if (i.action == Intent.ACTION_USER_PRESENT) unlocked(app) }
            }
            androidx.core.content.ContextCompat.registerReceiver(app, r, IntentFilter(Intent.ACTION_USER_PRESENT), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
            listening = true
        } catch (_: Exception) { }
        reschedule(app)
    }

    // ---------------- ringing ----------------

    private fun arrived(ctx: Context) {
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        val l = prune(ctx)
        if (l.isEmpty()) return
        if (p.prArrive && now >= p.prSnooze && inDay(p) && PhotoReminderRules.ringsOnArrival(now, p.prLastArrival)) {
            p.prLastArrival = now
            ring(ctx, l)
        } else { show(ctx, l, ""); arm(ctx, nextAt(ctx)) }
    }

    fun tick(ctx: Context) {
        val p = Prefs(ctx)
        if (!p.prOn) { clear(ctx); return }
        val l = prune(ctx)
        if (l.isEmpty()) { clear(ctx); return }
        ring(ctx, l)
    }

    private fun ring(ctx: Context, l: List<PhotoReminderRules.Item>) {
        val p = Prefs(ctx)
        val shut = locked(ctx)
        val repeating = p.prRepeats > 0
        val quiet = sleeping(p)
        val s = PhotoReminderRules.sound(shut, p.prLock, p.prOpen, phoneSilent(ctx), p.prSilent == "ring", quiet, inCall(ctx))
        val able = WaAccessibilityService.instance != null
        p.prSnooze = 0L
        // without Accessibility nothing could be read after the unlock, so nothing rings: the notification says what to switch on
        if (able) PhotoSound.play(ctx, s, PhotoReminderRules.total(l), p.prVoice == "sw", p.prSilent == "ring")
        show(ctx, l, if (able) "" else "Switch on SINNO accessibility first, so that SINNOGRAM can open the chat.")
        if (!repeating) p.prLastRing = System.currentTimeMillis()
        if (!quiet && PhotoReminderRules.repeats(p.prRepeat, p.prRepeats, shut)) {
            p.prRepeats = p.prRepeats + 1
            arm(ctx, System.currentTimeMillis() + PhotoReminderRules.REPEAT_MIN * 60_000L)
        } else { p.prRepeats = 0; arm(ctx, nextAt(ctx)) }
        if (!shut && !quiet) main.postDelayed({ PhotoReader.offer(ctx) }, 900)
    }

    // [P003] The phone was unlocked
    fun unlocked(ctx: Context, asked: Boolean = false) {
        PhotoSound.quiet()
        val p = Prefs(ctx)
        if (!p.prOn) return
        val l = prune(ctx)
        if (l.isEmpty()) { clear(ctx); return }
        if (!asked && (System.currentTimeMillis() < p.prSnooze || sleeping(p) || !inDay(p))) return
        if (p.prRepeats > 0) { p.prRepeats = 0; arm(ctx, nextAt(ctx)) }
        main.postDelayed({ PhotoReader.offer(ctx) }, 1200)
    }

    // Later / Not now: silence until the next time on the schedule
    fun later(ctx: Context) {
        PhotoSound.quiet()
        val p = Prefs(ctx)
        val at = nextAt(ctx)
        p.prSnooze = at
        p.prRepeats = 0
        arm(ctx, at)
        try { (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTE_ID) } catch (_: Exception) { }
    }

    // ---------------- the notification: how many, never who or what ----------------

    fun show(ctx: Context, l: List<PhotoReminderRules.Item>, note: String) {
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Photo reminder", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Customer photos that wait for you to unlock the phone. SINNOGRAM makes the sound itself."
                    setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                })
            if (!NotifyPrompt.canPost(ctx, CHANNEL)) return
            val open = PendingIntent.getActivity(ctx, 7642, Intent(ctx, PhotoUnlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val later = PendingIntent.getBroadcast(ctx, 7643, Intent(ctx, PhotoReminderReceiver::class.java).setAction(ACTION_LATER),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val shut = locked(ctx)
            val words = note.ifEmpty { if (shut) "Please unlock the phone so that SINNOGRAM can read them." else "Press Read now, or wait for the next reminder." }
            nm.notify(NOTE_ID, Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(PhotoReminderRules.waitingTitle(PhotoReminderRules.total(l)))
                .setContentText(words).setStyle(Notification.BigTextStyle().bigText(words))
                .setCategory(Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(open).setOnlyAlertOnce(false)
                .addAction(Notification.Action.Builder(null, if (shut) "Unlock" else "Read now", open).build())
                .addAction(Notification.Action.Builder(null, "Later", later).build())
                .build())
        } catch (_: Exception) { }
    }
}

// The alarm and the Later button
class PhotoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PhotoReminder.ACTION_TICK -> PhotoReminder.tick(context.applicationContext)
            PhotoReminder.ACTION_LATER -> PhotoReminder.later(context.applicationContext)
        }
    }
}

// "Unlock" on the notification: Android asks for your PIN or fingerprint first, then this opens for a moment and starts the reading
class PhotoUnlockActivity : LookActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PhotoReminder.unlocked(applicationContext, asked = true)
        finish()
    }
}
