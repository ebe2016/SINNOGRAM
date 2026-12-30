/*
 * File: App.kt
 * Purpose: Tracks whether a SINNOGRAM screen is actually in the foreground (A026).
 * What it does: Counts resumed activities through Application.ActivityLifecycleCallbacks
 *               (not usage stats). The floating-icon cycle uses this to tell full screen
 *               from icon-only, and to call moveTaskToBack when going to the half-screen panel.
 *               The lock-screen panel is ignored, because it is not the main app.
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // A031: before anything writes settings: fresh install, restored by Auto Backup, or upgrade?
        FirstRun.detect(this)
        AiUsage.init(this)    // B17: state and usage of each AI key
        AiAlerts.init(this)   // A034: AI failures for the 🔔 bell
        AiPolishIcon.install(this)   // ✨ AI polish icon on the text fields the user writes in
        ReplyReview.schedule(this)   // A060: hourly reply review + daily report (WorkManager; nothing if off)
        if (Prefs(this).lookMode != Look.MODE_DEVICE) Look.apply(this, Prefs(this).lookMode)
        Look.sync(this)   // SIN-A08: light or dark, and the fonts, before anything is drawn
        ProjectsNotify.schedule(this)   // SIN-A08.02: notify when a project needs Ismail
        // A087 (LRN-01): migrate the instructions into the register, sync with the Google Sheet every 30 min
        try { InstructionRegister.migrateIfNeeded(this); InstructionRegister.schedule(this); InstructionRegister.syncSoon(this) } catch (_: Exception) { }
        GroupGuardUpgrade.purgeIfNeeded(this)
        PhotoReminder.start(this)   // B18 (SIN-A28): remind to unlock the phone when a photo waits
        GroupHealth.start(this)   // B06: reading groups and replying in groups are two features; tell what is off
        // A031: renew the sign-in session (refresh token) and run the automatic backup if due
        AuthStore.refreshOnLaunch(this)
        // A045: upload any queued log lines / restore the log after a reinstall
        if (Prefs(this).logBackupOn) LogSync.kick(this, 8_000L)
        FullBackup.autoIfDue(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) {
                if (a is LockPanelActivity) return
                inc(a)
                Look.statusBar(a)   // B02: the status bar follows the top bar
                HomeLaunch.markLaunched()
                UpdateProgress.reconcile(a) // includes resumeIfAllowed after unknown-apps setting
                NotifyPrompt.onResume(a)
                InstallPrompts.onResume(a)
                GroupHealth.checkSoon(a)
                FullBackup.autoIfDue(a)
            }
            override fun onActivityPaused(a: Activity) {
                if (a is LockPanelActivity) return
                dec(a)
            }
            override fun onActivityCreated(a: Activity, s: Bundle?) { Look.statusBar(a) }
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) { drop(a) }
        })
    }

    // SIN-A07: the phone or the choice in Settings changed between light and dark
    override fun onConfigurationChanged(c: android.content.res.Configuration) {
        super.onConfigurationChanged(c)
        val was = Look.dark
        Look.sync(this)
        if (was != Look.dark) Look.redrawPanel?.invoke()
    }

    companion object {
        @Volatile private var resumed = 0
        @Volatile var topRef: WeakReference<Activity>? = null
            private set
        val top: Activity? get() = topRef?.get()

        fun inForeground(): Boolean = resumed > 0

        // Send the current SINNOGRAM task behind whatever the user was in (e.g. WhatsApp).
        // Does not finish the activity, so auto-reply and other state keep running.
        fun moveTaskToBack(): Boolean {
            val a = top ?: return false
            return try { a.moveTaskToBack(true) } catch (_: Exception) { false }
        }

        fun inc(a: Activity) {
            resumed++
            topRef = WeakReference(a)
        }
        fun dec(a: Activity) {
            resumed = (resumed - 1).coerceAtLeast(0)
            drop(a)
        }
        fun drop(a: Activity) {
            if (top === a) topRef = WeakReference(null)
        }
    }
}

// One-shot: drop any ReplyQueue jobs for chats that look like groups after the A026 safety fix.
object GroupGuardUpgrade {
    fun purgeIfNeeded(ctx: android.content.Context) {
        val prefs = Prefs(ctx)
        if (prefs.purgedGroupJobsA026) return
        val store = ChatStore(ctx)
        val n = ReplyQueue.purgeGroups(ctx) { job ->
            job.isGroup || store.chat(job.chatKey)?.group == true ||
                GroupGuard.looksLikeGroup(GroupGuard.Signals(
                    storedGroup = store.chat(job.chatKey)?.group == true,
                    notificationTitle = job.chatName
                ))
        }
        prefs.purgedGroupJobsA026 = true
        if (n > 0) store.log("-", "INFO", "Purged $n queued group auto-reply job(s)")
    }
}

