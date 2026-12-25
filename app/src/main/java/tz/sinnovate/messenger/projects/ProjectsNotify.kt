/*
 * File: ProjectsNotify.kt
 * Purpose: SIN-A08.02 – phone notifications for the things on the Bell.
 * What it does: Reads the sheets about every 15 minutes (Android decides the exact time) and notifies once per new thing that
 *               needs Ismail. The first reading gives one notification with the count, not one for each. A tap opens the
 *               thread. The lock screen shows no details. Only short marks of what already rang are kept on the phone.
 * Created: 2026-12-24 (A099)
 */
package tz.sinnovate.messenger

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object ProjectsNotify {
    const val CHANNEL = "projects_need_you"
    private const val WORK = "projects_check"
    private const val OLD_WORK = "minutes_inbox_check"      // the sample minutes check of A098
    private const val FILE = "sinno_projects_rang"
    private const val SUMMARY_ID = 8599

    fun schedule(ctx: Context) {
        try {
            val wm = WorkManager.getInstance(ctx.applicationContext)
            wm.cancelUniqueWork(OLD_WORK)
            wm.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequest.Builder(ProjectsWorker::class.java, 15, TimeUnit.MINUTES)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        } catch (_: Exception) { }
    }

    private fun mark(k: String) = Integer.toHexString(k.hashCode())

    fun check(ctx: Context) {
        if (!ProjectSheets.connected(ctx)) return
        val board = ProjectSheets.load(ctx)
        val needs = board.needs(ProjectSheets.today())
        val sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val first = !sp.contains("rang")
        val rang = sp.getStringSet("rang", emptySet()) ?: emptySet()
        val fresh = needs.filter { mark(ProjectBoard.ringKey(it.first, it.second)) !in rang }
        if (fresh.isNotEmpty()) {
            val posted = if (first || fresh.size > 3) post(ctx, SUMMARY_ID, ProjectBoard.needLine(needs.size), "Open the Bell to see them", home(ctx))
                else fresh.all { (i, n) ->
                    post(ctx, 8600 + (i.project + i.id).hashCode().and(0x7fffffff) % 100000, "${ProjectBoard.codeOf(i.project)}: ${n.label}", i.title,
                        ProjectThreadActivity.intent(ctx, i.project, i.id)) }
            if (!posted) return                                    // ring again next time
        }
        // a sheet that was not read keeps its old marks, so it does not ring twice when it comes back
        sp.edit().putStringSet("rang", needs.map { mark(ProjectBoard.ringKey(it.first, it.second)) }.toSet()).apply()
    }

    private fun home(ctx: Context): Intent = Intent(ctx, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra(MainActivity.EXTRA_BELL, true)

    private fun post(ctx: Context, id: Int, title: String, text: String, open: Intent): Boolean = try {
        if (!NotifyPrompt.canPost(ctx, CHANNEL)) false else {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Projects need you", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "A project needs your approval, decision or acceptance, or is blocked or late"
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                })
            val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val pub = Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_nl_bell).setContentTitle("SINNOGRAM").setContentText("A project needs you").build()
            nm.notify(id, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_nl_bell).setContentTitle(title).setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(pub)
                .setContentIntent(pi).setAutoCancel(true).build())
            true
        }
    } catch (_: Exception) { false }
}

class ProjectsWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result = try { ProjectsNotify.check(applicationContext); Result.success() } catch (_: Exception) { Result.success() }
}
