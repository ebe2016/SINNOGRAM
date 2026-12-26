/*
 * File: GroupHealth.kt
 * Purpose: Keeps the group features able to work: switches on what SINNOGRAM may switch on, and tells Ismail (SIN-A11, SIN-A10).
 * What it does: Checks what Group knowledge, Group replies and Group check need. It switches on by itself: watching the
 *               WhatsApp app a chosen group is in, its own link to the notifications, and the sound of a muted group (it holds
 *               the group in WhatsApp's chats list and taps Unmute, never anything else). Android lets only the owner switch
 *               on Notification access, Accessibility and background running, so for those it posts a notification that opens
 *               the right page. Each problem is told at most once a day, and again after it was solved and came back.
 *               It never sends a message.
 * Created: 2026-12-26 (B06)
 */
package tz.sinnovate.messenger

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object GroupHealth {
    const val CHANNEL = "group_features"
    private const val DAY = 24 * 3_600_000L

    // Something only the owner can switch on; button = the words of the button that opens the right page
    data class Need(val id: String, val title: String, val text: String, val button: String)

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    @Volatile private var due = false
    @Volatile private var lastLook = 0L
    @Volatile private var working = false

    fun start(ctx: Context) {
        val app = ctx.applicationContext
        try {
            if (Prefs(app).startTwoGroupFeatures())
                tell(app, "moved", "Group replies are off", "Reading groups and replying in groups are now two features. Choose the groups that SINNOGRAM may answer.", GroupsActivity.intent(app, GroupsActivity.REPLIES))
            WorkManager.getInstance(app).enqueueUniquePeriodicWork("group_health", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequest.Builder(GroupHealthWorker::class.java, 30, TimeUnit.MINUTES).build())
        } catch (_: Exception) { }
        checkSoon(app)
    }

    fun checkSoon(ctx: Context) {
        if (due) return
        due = true
        val app = ctx.applicationContext
        main.postDelayed({ due = false; io.execute { try { check(app) } catch (_: Exception) { } } }, 4_000L)
    }

    // ---- what is needed now ----
    private fun reads(p: Prefs) = p.gkOn && p.gkGroups.isNotEmpty()

    fun accessibilityOn(ctx: Context): Boolean = WaAccessibilityService.instance != null ||
        (Settings.Secure.getString(ctx.contentResolver, "enabled_accessibility_services") ?: "").contains(ctx.packageName + "/")

    fun needs(ctx: Context): List<Need> {
        val p = Prefs(ctx)
        val groups = reads(p) || p.anyGroupReplies()
        val out = ArrayList<Need>()
        if (!groups && !p.checkInviteAfterReply) return out
        if (groups && !SetupScan.notificationAccess(ctx)) out.add(Need("notif", "Notification access is off",
            "SINNOGRAM cannot read any group without it. Android lets only you switch it on: choose SINNOGRAM on the page that opens.", "Switch it on"))
        if (!accessibilityOn(ctx)) out.add(Need("a11y", "Accessibility is off",
            (if (p.checkInviteAfterReply) "Group check waits, and SINNOGRAM" else "SINNOGRAM") + " cannot see or switch on a muted group. Android lets only you switch this on: choose SINNOGRAM on the page that opens.", "Switch it on"))
        if (groups && (!SetupScan.ignoringBattery(ctx) || SetupScan.backgroundRestricted(ctx))) out.add(Need("battery", "Battery saving can stop SINNOGRAM",
            "Then messages are missed. On the page that opens choose Battery, then Unrestricted.", "Open the page"))
        if (reads(p) && AuthStore.session(ctx) == null) out.add(Need("signin", "The backup needs your sign-in",
            "The group messages are kept on this phone only, until you sign in.", "Sign in"))
        val muted = p.gkMuted.keys.filter { it in wanted(ctx, p) }
        if (muted.isNotEmpty()) out.add(Need("muted", if (muted.size == 1) "1 group is muted" else "${muted.size} groups are muted",
            wanted(ctx, p).filterKeys { it in muted }.values.joinToString(", ") + ". SINNOGRAM can miss messages of a muted group.", "Switch it on"))
        return out
    }

    fun openIntent(ctx: Context, id: String): Intent = when (id) {
        "notif" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        "a11y" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        "battery" -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))
        "signin" -> Intent(ctx, SignUpActivity::class.java)
        else -> GroupsActivity.intent(ctx, GroupsActivity.KNOWLEDGE)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    // The groups that must be heard: ticked for reading, or allowed to be answered. name key -> name
    private fun wanted(ctx: Context, p: Prefs): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        if (p.gkOn) p.gkGroups.forEach { out[GroupFeatures.nameKey(it.name)] = it.name }
        if (p.groups) ChatStore(ctx).groupChats().filter { p.groupReplies(it.key, it.name) }.forEach { out[GroupFeatures.nameKey(it.name)] = GroupFeatures.cleanName(it.name) }
        return out.filterKeys { it.isNotEmpty() }
    }

    // ---- [P001] switch on what may be switched on, tell the rest ----
    fun check(app: Context) {
        val p = Prefs(app)
        if (reads(p) || p.anyGroupReplies()) {
            val apps = p.gkGroups.filter { p.gkOn }.map { it.key } + ChatStore(app).groupChats().filter { p.groupReplies(it.key, it.name) }.map { it.key }
            if (!p.watchWhatsApp && apps.any { it.startsWith(WaListenerService.WA + "|") }) {
                p.watchWhatsApp = true
                tell(app, "watch_wa", "SINNOGRAM switched on: Watch WhatsApp", "A group you chose is in WhatsApp, and SINNOGRAM was not watching it.", GroupsActivity.intent(app, GroupsActivity.KNOWLEDGE))
            }
            if (!p.watchBusiness && apps.any { it.startsWith(WaListenerService.WAB + "|") }) {
                p.watchBusiness = true
                tell(app, "watch_wab", "SINNOGRAM switched on: Watch WhatsApp Business", "A group you chose is in WhatsApp Business, and SINNOGRAM was not watching it.", GroupsActivity.intent(app, GroupsActivity.KNOWLEDGE))
            }
            if (SetupScan.notificationAccess(app) && !WaListenerService.connected)
                try { NotificationListenerService.requestRebind(ComponentName(app, WaListenerService::class.java)) } catch (_: Exception) { }
        }
        if (reads(p)) GroupKnowledge.syncSoon(app, 1_000L)
        val now = System.currentTimeMillis()
        val open = needs(app)
        val told = p.gkTold.filterKeys { k -> open.any { it.id == k } }.toMutableMap()
        open.filter { now - (told[it.id] ?: 0L) >= DAY }.forEach { if (tell(app, it.id, it.title, it.text, openIntent(app, it.id))) told[it.id] = now }
        p.gkTold = told
    }

    private fun tell(ctx: Context, id: String, title: String, text: String, open: Intent): Boolean = try {
        ChatStore(ctx).log("-", "INFO", "$title. $text")
        if (!NotifyPrompt.canPost(ctx, CHANNEL)) false else {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Group features", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Something the group features need was off, or was switched on for you"
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                })
            val n = 8700 + (id.hashCode() and 0x7fffffff) % 1000
            nm.notify(n, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_nl_bell).setContentTitle(title).setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(PendingIntent.getActivity(ctx, n, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true).build())
            true
        }
    } catch (_: Exception) { false }

    // ---- [P002] muted groups ----

    // Remember which wanted groups on screen are muted; returns their names as WhatsApp shows them
    private fun look(p: Prefs, want: Map<String, String>, rows: Map<String, Boolean>): List<String> {
        val was = p.gkMuted
        val now = was.toMutableMap()
        val muted = ArrayList<String>()
        rows.forEach { (name, isMuted) ->
            val k = GroupFeatures.nameKey(name)
            if (k !in want) return@forEach
            if (isMuted) { muted.add(name); if (k !in now) now[k] = System.currentTimeMillis() } else now.remove(k)
        }
        if (now != was) p.gkMuted = now
        return muted
    }

    // WhatsApp's screen changed. Cheap: looks at most every 4 seconds, and only when a group was chosen.
    fun onWhatsApp(a: WaAccessibilityService) {
        val now = System.currentTimeMillis()
        if (working || now - lastLook < 4_000L) return
        lastLook = now
        val p = Prefs(a)
        if (!reads(p) && !p.anyGroupReplies()) return
        val rows = a.chatRowsMuted() ?: return
        val muted = look(p, wanted(a, p), rows)
        val next = muted.firstOrNull { now - (p.gkUnmutedAt[GroupFeatures.nameKey(it)] ?: 0L) >= DAY } ?: return      // at most once a day for one group
        if (ChatScan.busy || !GroupCheck.tryBegin()) return
        working = true
        Thread({
            try { Thread.sleep(1_200); switchOn(a, p, next) } catch (_: Exception) { } finally { working = false; GroupCheck.end() }
        }, "group-unmute").start()
    }

    // Hold the group in the chats list, tap Unmute, look again. Tells what happened. Background thread only.
    private fun switchOn(a: WaAccessibilityService, p: Prefs, name: String): Boolean {
        fun isMuted() = a.chatRowsMuted()?.entries?.firstOrNull { it.key.equals(name, true) }?.value
        if (isMuted() != true || !a.holdChatsRow(name)) return false
        Thread.sleep(700)
        val tapped = a.clickUnmute()
        Thread.sleep(900)
        if (!tapped && a.rowIsHeld()) { a.goBack(); Thread.sleep(500) }
        val ok = tapped && isMuted() == false
        val k = GroupFeatures.nameKey(name)
        p.gkUnmutedAt = p.gkUnmutedAt + (k to System.currentTimeMillis())
        val home = GroupsActivity.intent(a, GroupsActivity.KNOWLEDGE)
        if (ok) {
            p.gkMuted = p.gkMuted - k
            tell(a, "on_$k", "SINNOGRAM switched on: $name", "This group was muted in WhatsApp. It makes a sound again, and SINNOGRAM can hear it.", home)
        } else {
            tell(a, "on_$k", "$name is still muted", "SINNOGRAM could not switch it on. In WhatsApp hold the group and tap the bell at the top.", home)
        }
        return ok
    }

    // "Check my groups now": goes through WhatsApp's chats list once. The owner tapped it, so the screen may move.
    fun checkGroupsNow(ctx: Context, onDone: (String) -> Unit) {
        val app = ctx.applicationContext
        fun done(s: String) { main.post { onDone(s) } }
        val a = WaAccessibilityService.instance ?: run { done("Accessibility is off, so SINNOGRAM cannot look at the groups. Switch it on first."); return }
        val p = Prefs(app)
        val want = wanted(app, p)
        if (want.isEmpty()) { done("Choose a group first."); return }
        if (ChatScan.busy || !GroupCheck.tryBegin()) { done("SINNOGRAM is busy in WhatsApp. Try again in a minute."); return }
        working = true
        Thread({
            val seen = HashSet<String>(); val on = ArrayList<String>(); val still = ArrayList<String>()
            var reached = false
            try {
                val apps = listOf(WaListenerService.WA to p.watchWhatsApp, WaListenerService.WAB to p.watchBusiness)
                    .filter { it.second && SetupScan.installed(app, it.first) }.map { it.first }
                for (pkg in apps) {
                    if (seen.size == want.size || !ChatOpener.toChatsList(app, a, pkg) { false }) continue
                    reached = true
                    repeat(4) { a.scrollBackward(); Thread.sleep(250) }
                    var turns = 0; var stuck = 0; var lastRows: Set<String> = emptySet()
                    while (turns < 40 && stuck < 2 && seen.size < want.size && (app.getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive) {
                        val rows = a.chatRowsMuted() ?: break
                        rows.keys.map { GroupFeatures.nameKey(it) }.filter { it in want }.forEach { seen.add(it) }
                        look(p, want, rows).forEach { n -> if (switchOn(a, p, n)) on.add(n) else still.add(n) }
                        if (rows.keys == lastRows) stuck++ else stuck = 0
                        lastRows = rows.keys
                        a.scrollForward(); Thread.sleep(700); turns++
                    }
                }
            } catch (_: Exception) { } finally { working = false; GroupCheck.end() }
            val missing = want.filterKeys { it !in seen }.values
            done(if (!reached) "SINNOGRAM could not open WhatsApp's chats list. Open WhatsApp and try again." else listOfNotNull(
                if (on.isNotEmpty()) "Switched on: ${on.distinct().joinToString(", ")}." else null,
                if (still.isNotEmpty()) "Still muted: ${still.distinct().joinToString(", ")}. In WhatsApp hold the group and tap the bell at the top." else null,
                if (missing.isNotEmpty()) "Not found in the chats list: ${missing.joinToString(", ")}. An archived group gives no notifications; take it out of the archive." else null
            ).joinToString(" ").ifBlank { "Every group you chose is on." })
        }, "group-look").start()
    }
}

class GroupHealthWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result = try { GroupHealth.check(applicationContext); Result.success() } catch (_: Exception) { Result.success() }
}
