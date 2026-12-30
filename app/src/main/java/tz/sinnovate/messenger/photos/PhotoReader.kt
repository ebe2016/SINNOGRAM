/*
 * File: PhotoReader.kt
 * Purpose: SIN-A28 (B18) – opens the chats with a waiting photo, reads the photos for the AI and comes back.
 * What it does:
 *   - offer(): the bar "Reading 3 photos in 5 seconds" with Start now and Not now.
 *   - Then, for each chat: opens it in WhatsApp, taps the photo so that WhatsApp saves it, and takes the saved picture. When the
 *     picture cannot be taken from the phone's photos, it opens the photo and takes a screenshot of it, which is kept only in memory
 *     and goes with the customer's message to the AI. Nothing is typed and nothing is sent from here.
 *   - A touch on the screen or Stop ends it at once and leaves WhatsApp to you. At the end you are back where you were.
 *   - "View once" photos, videos and stickers are never opened.
 *   - The answer itself goes the usual way (WaListenerService.answerPhotos): same rules, same check before sending.
 * Created: 2026-12-30 (B18)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout

object PhotoReader {
    const val COUNTDOWN = 5
    private const val PER_CHAT = 3       // at most three photos of one chat at a time
    private val main = Handler(Looper.getMainLooper())

    @Volatile var busy = false
        private set
    @Volatile private var stopped = false
    private var counting = false
    private var shown: View? = null
    private var shownBy: WindowManager? = null

    // [P001] The bar with the five seconds (main thread)
    fun offer(ctx: Context) {
        val app = ctx.applicationContext
        val svc = WaAccessibilityService.instance
        val n = PhotoReminderRules.total(PhotoReminder.list(app))
        if (busy || counting || n == 0 || PhotoReminder.locked(app) || PhotoReminder.inCall(app)) return
        if (svc == null) { PhotoReminder.show(app, PhotoReminder.list(app), "Switch on SINNO accessibility first, so that SINNOGRAM can open the chat."); return }
        if (ChatScan.busy || WaitingScan.busy || GroupReadSession.reading || GroupAddAfterReply.workActive(app)) return   // the next reminder asks again
        counting = true
        count(svc, app, COUNTDOWN)
    }

    private fun count(svc: WaAccessibilityService, app: Context, left: Int) {
        if (!counting) return
        if (PhotoReminder.locked(app)) { endCount(); return }
        if (left <= 0) { endCount(); start(app); return }
        val n = PhotoReminderRules.total(PhotoReminder.list(app))
        if (n == 0) { endCount(); return }
        put(svc, countView(svc, n, left, { endCount(); start(app) }, { endCount(); PhotoReminder.later(app) }), false)
        if (shown == null) { counting = false; return }
        main.postDelayed({ count(svc, app, left - 1) }, 1000)
    }

    private fun endCount() { counting = false; main.removeCallbacksAndMessages(null); hide() }

    // [P002] The reading itself (background thread)
    private fun start(app: Context) {
        val a = WaAccessibilityService.instance ?: return
        if (busy) return
        busy = true; stopped = false
        val from = a.currentPkg()
        val chatBefore = if (a.whatsAppInFront()) a.readOpenChat()?.name else null
        Thread {
            var read = 0
            try {
                val items = PhotoReminder.list(app)
                val all = PhotoReminderRules.total(items)
                var at = 0
                for (i in items) {
                    if (stopped) break
                    var why = ""
                    val got = try { one(app, a, i, { k -> bar(a, (at + k).coerceAtMost(all), all) }) { why = it } } catch (_: Exception) { why = "WhatsApp could not be read."; emptyList() }
                    at += i.count
                    if (got.isNotEmpty()) { read += got.size; hand(app, i, got) }
                    else if (!stopped) PhotoReminder.failed(app, i, why.ifBlank { "the photo was not found in the chat." })
                }
            } catch (_: Exception) { }
            val byHand = stopped
            if (!byHand) try { back(app, a, from, chatBefore) } catch (_: Exception) { }
            main.post {
                hide(); busy = false
                val left = PhotoReminder.list(app)
                if (left.isNotEmpty()) PhotoReminder.show(app, left, if (byHand) "You stopped the reading. They are read at the next reminder." else "They could not be read now. The next reminder tries again.")
                PhotoReminder.reschedule(app)
            }
        }.start()
    }

    private fun pause(ms: Long) { val end = System.currentTimeMillis() + ms; while (System.currentTimeMillis() < end && !stopped) Thread.sleep(100) }
    private fun waitFor(ms: Long, ok: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end && !stopped) { if (ok()) return true; Thread.sleep(200) }
        return !stopped && ok()
    }

    // One chat: its newest photos, oldest first
    private fun one(app: Context, a: WaAccessibilityService, i: PhotoReminderRules.Item, step: (Int) -> Unit, why: (String) -> Unit): List<String> {
        step(1)
        if (!ChatOpener.open(app, a, i.name, i.pkg) { stopped }) { why("the chat could not be opened."); return emptyList() }
        pause(900)
        var seen = a.chatPhotos().size
        var tries = 0
        while (seen == 0 && tries < 3 && !stopped) { a.scrollBackward(); pause(700); seen = a.chatPhotos().size; tries++ }
        if (seen == 0) { why("the photo was not found in the chat (a \"view once\" photo cannot be read)."); return emptyList() }
        val out = mutableListOf<String>()
        val want = minOf(i.count, seen, PER_CHAT)
        for (k in 0 until want) {
            if (stopped) break
            step(k + 1)
            val fromEnd = want - k            // counted from the newest, because a saved photo can change its height
            fun here() = a.chatPhotos().let { l -> l.getOrNull(l.size - fromEnd) }
            val photo = here() ?: break
            if (a.photoNeedsDownload(photo)) {
                val t0 = System.currentTimeMillis()
                a.tapPhotoDownload(photo)
                if (!waitFor(15_000) { here()?.let { !a.photoNeedsDownload(it) } == true }) { why("WhatsApp could not download it (check the internet)."); continue }
                val file = saved(app, i, t0)
                if (file != null) { out.add(file); continue }
            }
            val open = here() ?: break
            if (!a.tapPhoto(open) || !waitFor(4_000) { a.whatsAppInFront() && a.readOpenChat() == null }) { why("the photo did not open."); continue }
            pause(900)
            val shot = withoutBar { a.screenshotBase64() }
            if (shot.first != null) out.add(shot.first!!) else why("the screenshot did not work: ${shot.second}.")
            a.goBack()
            waitFor(3_000) { a.readOpenChat() != null }
            pause(300)
        }
        return if (stopped && out.size < want) emptyList() else out
    }

    // The file WhatsApp has just saved. Used only when it is certain whose photo it is: exactly one new file, and no photo from
    // another chat in the same moment. Otherwise the opened photo is taken by screenshot.
    private fun saved(app: Context, i: PhotoReminderRules.Item, since: Long): String? {
        for (n in 0 until 3) {
            pause(700)
            val l = ImageUtil.recentWhatsAppPhotos(app, i.pkg, since, 2)
            if (l.size > 1 || WaListenerService.instance?.photoFromAnotherChat(i.key, since - 60_000) != false) return null
            if (l.size == 1) return ImageUtil.uriToBase64(app, l[0])
        }
        return null
    }

    private fun withoutBar(f: () -> Pair<String?, String>): Pair<String?, String> {
        main.post { shown?.visibility = View.INVISIBLE }
        Thread.sleep(300)
        return try { f() } finally { main.post { shown?.visibility = View.VISIBLE } }
    }

    private fun hand(app: Context, i: PhotoReminderRules.Item, got: List<String>) {
        main.post {
            val s = WaListenerService.instance
            if (s != null) { PhotoReminder.drop(app, i.key); s.answerPhotos(i.key, i.name, i.group, i.pkg, got) }
        }
    }

    // Back to where you were
    private fun back(app: Context, a: WaAccessibilityService, from: String?, chat: String?) {
        if (from == WaListenerService.WA || from == WaListenerService.WAB) {
            if (chat != null) ChatOpener.open(app, a, chat, from) { stopped } else ChatOpener.toChatsList(app, a, from) { stopped }
            return
        }
        val home = app.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName?.lowercase()
        val i = if (from == null || from == home) null else app.packageManager.getLaunchIntentForPackage(from)
        if (i == null) a.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
        else main.post { try { app.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { } }
    }

    // ---------------- the bar ----------------

    private fun bar(a: WaAccessibilityService, k: Int, n: Int) = main.post { if (busy && !stopped) put(a, readView(a, k, n) { stop() }, true) }

    private fun stop() { stopped = true; hide() }

    private fun put(svc: WaAccessibilityService, v: View, reading: Boolean) {
        hide()
        try {
            val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            // while reading, any touch beside the bar also stops it (taps made by SINNOGRAM itself are not touches)
            if (reading) v.setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) stop(); false }
            wm.addView(v, WindowManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM })
            shown = v; shownBy = wm
        } catch (_: Exception) { shown = null }
    }

    private fun hide() {
        val v = shown ?: return
        shown = null
        try { shownBy?.removeView(v) } catch (_: Exception) { }
    }

    // The bars themselves; also drawn in the screen test, without WhatsApp
    private fun box(c: Context, title: String, words: String, vararg buttons: Triple<String, Int, () -> Unit>): View {
        val col = ProjectsUi.column(c).apply {
            background = Look.box(c, 0xFF1C3557.toInt(), 18)
            val p = UiKit.dp(c, 14); setPadding(p, p, p, p)
        }
        col.addView(ProjectsUi.words(c, title, 1f, 0xFFFFFFFF.toInt(), true))
        col.addView(ProjectsUi.words(c, words, -1f, 0xFFD9E3EE.toInt()))
        val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.forEach { (label, kind, go) ->
            line.addView(UiKit.button(c, label, false) { go() }.apply {
                val bg = if (kind == 1) Look.ACCENT else 0xFFFFFFFF.toInt()
                background = Look.box(c, bg, 12); setTextColor(if (kind == 1) Look.ON_ACCENT else 0xFF1558A8.toInt()); typeface = Look.bold
                minHeight = UiKit.dp(c, 48)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (line.childCount > 0) leftMargin = UiKit.dp(c, 8); topMargin = UiKit.dp(c, 10) }
            })
        }
        col.addView(line)
        return col
    }

    private fun photos(n: Int) = if (n == 1) "1 photo" else "$n photos"

    fun countView(c: Context, n: Int, left: Int, go: () -> Unit, no: () -> Unit): View =
        box(c, "Reading ${photos(n)} in $left second" + (if (left == 1) "" else "s"), "WhatsApp opens for about half a minute, then you come back here.",
            Triple("Start now", 1, go), Triple("Not now", 0, no))

    fun readView(c: Context, k: Int, n: Int, stop: () -> Unit): View =
        box(c, "Reading photo $k of $n", "Touch the screen or press Stop and SINNOGRAM leaves WhatsApp to you.", Triple("Stop", 0, stop))
}
