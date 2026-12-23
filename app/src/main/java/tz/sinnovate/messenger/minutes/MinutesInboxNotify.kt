/*
 * File: MinutesInboxNotify.kt
 * Purpose: IN-002 – notify Ismail in SINNOGRAM when a minute is addressed to him or a thread needs him to chip in or close.
 * What it does: Checks the minutes data source on app start and about every 15 minutes. Posts one notification per
 *               new minute that needs Ismail. Tapping it opens that thread. The lock-screen text hides the minute.
 *               Sample mode uses the same path so a waiting sample thread can be opened from the notification.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object MinutesInboxNotify {
    const val CHANNEL = "minutes_inbox"
    const val WORK = "minutes_inbox_check"
    const val EXTRA_THREAD = "minutes_thread"

    fun schedule(ctx: Context) {
        try {
            val req = PeriodicWorkRequest.Builder(MinutesInboxWorker::class.java, 15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(ctx.applicationContext)
                .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
        } catch (_: Exception) { }
        checkSoon(ctx)
    }

    fun checkSoon(ctx: Context) {
        val app = ctx.applicationContext
        Thread { try { check(app) } catch (_: Exception) { } }.start()
    }

    fun check(ctx: Context) {
        val snap = MinutesInboxSources.current().load(ctx)
        val notified = SampleMinutesSource.notifiedKeys(ctx)
        val fresh = mutableListOf<String>()
        for (thread in snap.threads) {
            val last = thread.last ?: continue
            if (!MinutesInbox.needsIsmail(thread) && !MinutesInbox.needsIsmail(last)) continue
            val key = SampleMinutesSource.minuteKey(last)
            if (key in notified) continue
            if (post(ctx, thread, last)) fresh.add(key)
        }
        if (fresh.isNotEmpty()) SampleMinutesSource.markNotified(ctx, fresh)
    }

    fun post(ctx: Context, thread: MinutesInbox.Thread, minute: MinutesInbox.Minute): Boolean {
        return try {
            if (!NotifyPrompt.canPost(ctx, CHANNEL)) return false
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "AI minutes",
                    NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "A minute needs Ismail to reply or close a thread"
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                })
            }
            val id = (thread.key.hashCode() and 0x7fffffff) % 100000 + 8600
            val open = Intent(ctx, MinutesInboxActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_THREAD, thread.key)
            val pi = PendingIntent.getActivity(ctx, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val title = "A minute needs you"
            val text = thread.subject + " · " + (minute.nextAction.ifBlank { "Reply or close this thread" })
            val pub = Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("SINNOGRAM")
                .setContentText("A minute needs you")
                .build()
            val n = Notification.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(pub)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(id, n)
            true
        } catch (_: Exception) { false }
    }
}

class MinutesInboxWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        MinutesInboxNotify.check(applicationContext)
        return Result.success()
    }
}
