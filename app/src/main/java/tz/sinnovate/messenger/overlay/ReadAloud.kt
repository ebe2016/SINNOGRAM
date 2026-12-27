/*
 * File: ReadAloud.kt
 * Purpose: SIN-A12 (B07) – Read aloud from the floating button: hold the floating button, then "Read the whole
 *          screen" or "Read a part of the screen" (approved drawing SINNOGRAM_READALOUD_APPROVE_ver001, 27 Dec 2026).
 * What it does:
 *   - Takes the text on screen from SINNOGRAM's Accessibility service (only when you ask), in reading order, skipping
 *     buttons and menus, and reads it with the phone's voice: a Swahili voice for Swahili text when the phone has one,
 *     otherwise the normal voice. Nothing leaves the phone; it works offline.
 *   - Read a part: the screen dims; drag the box (corners or middle) over what you want read, or tap one message to
 *     read only that, then "Read this part".
 *   - While reading: the piece being read is marked on screen with an amber frame, and a bar at the bottom gives
 *     ⏮ back, ⏸ pause / ▶ go on, ⏭ next, speed (0.75× – 1.5×) and ✕ stop, plus actions that fit: "Reply to this"
 *     (only in WhatsApp: opens Smart Reply Studio for that chat), Copy and Share (the piece being read).
 *   - ReadAloudText holds the pure rules (order, duplicates, language, pieces in the box), mirrored in
 *     tools/test_readaloud_b07.py.
 * Created: 2026-12-27 (B07)
 */
package tz.sinnovate.messenger

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

// ---------------- pure rules ----------------
object ReadAloudText {
    data class Piece(val text: String, val l: Int, val t: Int, val r: Int, val b: Int)

    // [P001] Reading order: top to bottom, then left to right (rows within 12 px); a piece whose text is already
    // inside a bigger piece at the same place (a parent repeating its child) is read once
    fun order(list: List<Piece>): List<Piece> {
        val sorted = list.sortedWith(compareBy<Piece>({ it.t / 12 }, { it.l }))
        val out = mutableListOf<Piece>()
        for (p in sorted) {
            val dup = out.any { o -> (o.text == p.text) || (o.text.contains(p.text) && inside(p, o)) || (p.text.contains(o.text) && inside(o, p) && o.text.length > 20) }
            if (!dup) out.add(p)
        }
        // a bigger piece that only repeats children already listed is dropped
        return out.filter { p -> !(p.text.length > 40 && out.count { c -> c !== p && inside(c, p) && p.text.contains(c.text) } >= 2) }
    }

    fun inside(a: Piece, b: Piece): Boolean = a.l >= b.l - 2 && a.t >= b.t - 2 && a.r <= b.r + 2 && a.b <= b.b + 2

    // [P002] Swahili or not (decides the voice)
    private val SW = Regex("\\b(na|ya|wa|kwa|ni|za|la|habari|asante|kozi|naomba|nataka|lini|gani|kiasi|kulipa|nalipaje|tafadhali|karibu|sana|hii|hiyo|kwamba|lakini|pia|mimi|wewe|yetu|yako)\\b")
    fun isSwahili(text: String): Boolean {
        val words = text.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return false
        return SW.findAll(text.lowercase()).count() * 4 >= words.size
    }

    // [P003] The pieces in the chosen box (at least half of a piece inside it); a tap = the smallest piece under it
    fun inBox(list: List<Piece>, l: Int, t: Int, r: Int, b: Int): List<Piece> = list.filter { p ->
        val w = (minOf(p.r, r) - maxOf(p.l, l)).coerceAtLeast(0); val h = (minOf(p.b, b) - maxOf(p.t, t)).coerceAtLeast(0)
        val area = (p.r - p.l).toLong() * (p.b - p.t)
        area > 0 && w.toLong() * h * 2 >= area
    }

    fun atPoint(list: List<Piece>, x: Int, y: Int): Piece? =
        list.filter { x >= it.l && x <= it.r && y >= it.t && y <= it.b }.minByOrNull { (it.r - it.l).toLong() * (it.b - it.t) }

    val SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    fun speedLabel(s: Float): String = String.format(Locale.US, "%.2f", s).trimEnd('0').trimEnd('.').let { if (it.contains('.')) it else "$it.0" } + "×"
    fun nextSpeed(cur: Float): Float = SPEEDS[(SPEEDS.indexOfFirst { kotlin.math.abs(it - cur) < 0.01f } + 1).mod(SPEEDS.size)]
}

// ---------------- the reader (main thread) ----------------
class ReadAloud(private val ctx: Context, private val onReply: () -> Unit) {

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var swahili: Locale? = null
    private var pieces: List<ReadAloudText.Piece> = emptyList()
    private var index = 0
    private var paused = false
    private var speed = 1.0f
    private var inWhatsApp = false
    private var frame: FrameView? = null
    private var bar: View? = null
    private var picker: View? = null
    private var pauseBtn: TextView? = null
    private var nowText: TextView? = null
    private var speedBtn: TextView? = null
    val active get() = bar != null || picker != null

    private fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()
    private fun type() = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
    private fun toast(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_LONG).show()

    // [P004] What is on screen now (the floating windows are hidden by the caller first)
    private fun capture(): List<ReadAloudText.Piece>? {
        val a11y = WaAccessibilityService.instance
        if (a11y == null) { toast("Turn on SINNO accessibility first – it lets SINNOGRAM see the text on screen."); return null }
        inWhatsApp = a11y.whatsAppInFront()
        val list = a11y.screenTexts().map { ReadAloudText.Piece(it.text, it.bounds.left, it.bounds.top, it.bounds.right, it.bounds.bottom) }
        if (list.isEmpty()) { toast("There is no text on this screen to read (a picture or a scanned page cannot be read aloud)."); return null }
        return list
    }

    fun readWhole() { stop(); capture()?.let { start(it) } }

    fun readPart() {
        stop()
        val list = capture() ?: return
        showPicker(list)
    }

    // ---------------- speaking ----------------

    private fun start(list: List<ReadAloudText.Piece>) {
        pieces = list; index = 0; paused = false
        showBar(); showFrame()
        if (tts == null) {
            tts = TextToSpeech(ctx.applicationContext) { st ->
                main.post {
                    ready = st == TextToSpeech.SUCCESS
                    if (!ready) { toast("This phone has no voice for reading aloud. Install one in Settings → Text-to-speech."); stop(); return@post }
                    val sw = Locale("sw", "TZ")
                    swahili = try { if ((tts?.isLanguageAvailable(sw) ?: -2) >= TextToSpeech.LANG_AVAILABLE) sw else null } catch (_: Exception) { null }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) { main.post { if (id == "p$index" && !paused) { index++; speakCurrent() } } }
                        @Deprecated("old") override fun onError(id: String?) { main.post { if (id == "p$index" && !paused) { index++; speakCurrent() } } }
                    })
                    speakCurrent()
                }
            }
        } else if (ready) speakCurrent()
    }

    private fun speakCurrent() {
        val e = tts ?: return
        if (index >= pieces.size) { stop(); return }
        val p = pieces[index]
        val sw = ReadAloudText.isSwahili(p.text)
        try { e.language = if (sw && swahili != null) swahili else Locale.getDefault() } catch (_: Exception) { }
        e.setSpeechRate(speed)
        updateUi(sw)
        e.speak(p.text.take(TextToSpeech.getMaxSpeechInputLength() - 1), TextToSpeech.QUEUE_FLUSH, null, "p$index")
    }

    private fun go(step: Int) {
        if (pieces.isEmpty()) return
        index = (index + step).coerceIn(0, pieces.size - 1)
        paused = false
        speakCurrent()
    }

    private fun togglePause() {
        if (paused) { paused = false; speakCurrent() } else { paused = true; tts?.stop(); updateUi(null) }
    }

    fun stop() {
        try { tts?.stop() } catch (_: Exception) { }
        listOf(bar, frame, picker).forEach { v -> v?.let { try { wm.removeView(it) } catch (_: Exception) { } } }
        bar = null; frame = null; picker = null; pieces = emptyList(); paused = false
    }

    fun shutdown() { stop(); try { tts?.shutdown() } catch (_: Exception) { }; tts = null; ready = false }

    // ---------------- the amber frame on the piece being read ----------------

    private inner class FrameView : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(3).toFloat(); color = Color.rgb(242, 161, 0) }
        private val fill = Paint().apply { color = Color.argb(40, 255, 214, 0) }
        var box: Rect? = null
        private val loc = IntArray(2)
        override fun onDraw(c: Canvas) {
            val b = box ?: return
            getLocationOnScreen(loc)
            val r = RectF((b.left - loc[0] - dp(3)).toFloat(), (b.top - loc[1] - dp(3)).toFloat(), (b.right - loc[0] + dp(3)).toFloat(), (b.bottom - loc[1] + dp(3)).toFloat())
            c.drawRoundRect(r, dp(8).toFloat(), dp(8).toFloat(), fill)
            c.drawRoundRect(r, dp(8).toFloat(), dp(8).toFloat(), paint)
        }
    }

    private fun showFrame() {
        val f = FrameView()
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        try { wm.addView(f, lp); frame = f } catch (_: Exception) { }
    }

    // ---------------- the control bar ----------------

    private fun key(label: String, big: Boolean = false, desc: String, onTap: () -> Unit) = TextView(ctx).apply {
        text = label; gravity = Gravity.CENTER; textSize = if (big) 24f else 18f; contentDescription = desc
        setTextColor(if (big) Color.rgb(28, 53, 87) else Color.WHITE)
        background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(if (big) Color.WHITE else Color.argb(36, 255, 255, 255))
        }
        val s = if (big) dp(60) else dp(48)
        layoutParams = LinearLayout.LayoutParams(s, s).apply { leftMargin = dp(4); rightMargin = dp(4) }
        setOnClickListener { onTap() }
    }

    private fun action(label: String, onTap: () -> Unit) = Button(ctx).apply {
        text = label; isAllCaps = false; textSize = 13.5f; setTextColor(Color.WHITE)
        background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(Color.argb(36, 255, 255, 255)) }
        minHeight = dp(44); minimumHeight = dp(44)
        setOnClickListener { onTap() }
    }

    private fun current(): String = pieces.getOrNull(index)?.text.orEmpty()

    private fun showBar() {
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = dp(22).toFloat(); setColor(Color.rgb(28, 53, 87)) }
            elevation = dp(10).toFloat()
        }
        nowText = TextView(ctx).apply { setTextColor(Color.argb(230, 255, 255, 255)); textSize = 13.5f; setPadding(dp(4), 0, 0, dp(6)) }
        col.addView(nowText)
        val keys = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        keys.addView(key("⏮", desc = "Back") { go(-1) })
        pauseBtn = key("⏸", true, "Pause") { togglePause() }
        keys.addView(pauseBtn)
        keys.addView(key("⏭", desc = "Next") { go(1) })
        speedBtn = key("1.0×", desc = "Speed") {
            speed = ReadAloudText.nextSpeed(speed); speedBtn?.text = ReadAloudText.speedLabel(speed)
            if (!paused) speakCurrent()
        }.apply { textSize = 14f }
        keys.addView(speedBtn)
        keys.addView(key("✕", desc = "Stop") { stop() })
        col.addView(keys)
        val rel = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(8), 0, 0) }
        if (inWhatsApp) rel.addView(action("✍ Reply to this") { stop(); onReply() }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f))
        rel.addView(action("⧉ Copy") {
            try {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SINNOGRAM", current()))
                Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
        rel.addView(action("⇪ Share") {
            try {
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, current()), "Share")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) { }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
        col.addView(rel)
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT, type(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.BOTTOM; x = 0; y = dp(16); horizontalMargin = 0.03f
        }
        try { wm.addView(col, lp); bar = col } catch (_: Exception) { toast("SINNOGRAM needs 'Display over other apps' for Read aloud.") }
        updateUi(null)
    }

    private fun updateUi(sw: Boolean?) {
        val n = pieces.size
        val voice = when (sw) { true -> if (swahili != null) " · Swahili voice" else " · normal voice (no Swahili voice on this phone)"; false -> ""; null -> "" }
        nowText?.text = (if (paused) "Paused · " else "🔊 Reading ") + "${(index + 1).coerceAtMost(n)} of $n" + voice
        pauseBtn?.text = if (paused) "▶" else "⏸"
        pauseBtn?.contentDescription = if (paused) "Go on" else "Pause"
        frame?.let { f ->
            f.box = pieces.getOrNull(index)?.let { Rect(it.l, it.t, it.r, it.b) }
            f.invalidate()
        }
    }

    // ---------------- choosing a part ----------------

    @SuppressLint("ClickableViewAccessibility")
    private fun showPicker(list: List<ReadAloudText.Piece>) {
        val dm = ctx.resources.displayMetrics
        val box = RectF(dp(20).toFloat(), dm.heightPixels * 0.2f, dm.widthPixels - dp(20).toFloat(), dm.heightPixels * 0.45f)
        val root = android.widget.FrameLayout(ctx)
        val canvasView = object : View(ctx) {
            private val dim = Paint().apply { color = Color.argb(140, 15, 25, 35) }
            private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(3).toFloat(); color = Color.rgb(242, 161, 0) }
            private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(242, 161, 0) }
            private val clear = Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }
            private val loc = IntArray(2)
            init { setLayerType(LAYER_TYPE_SOFTWARE, null) }
            override fun onDraw(c: Canvas) {
                getLocationOnScreen(loc)
                val b = RectF(box.left - loc[0], box.top - loc[1], box.right - loc[0], box.bottom - loc[1])
                c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)
                c.drawRoundRect(b, dp(10).toFloat(), dp(10).toFloat(), clear)
                c.drawRoundRect(b, dp(10).toFloat(), dp(10).toFloat(), edge)
                listOf(b.left to b.top, b.right to b.top, b.left to b.bottom, b.right to b.bottom).forEach { (x, y) -> c.drawCircle(x, y, dp(10).toFloat(), dot) }
            }
        }
        var mode = 0; var lx = 0f; var ly = 0f; var downX = 0f; var downY = 0f; var downAt = 0L
        val grab = dp(28).toFloat()
        canvasView.setOnTouchListener { v, ev ->
            val x = ev.rawX; val y = ev.rawY
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = x; downY = y; lx = x; ly = y; downAt = ev.eventTime
                    mode = when {
                        kotlin.math.hypot((x - box.left).toDouble(), (y - box.top).toDouble()) < grab -> 1
                        kotlin.math.hypot((x - box.right).toDouble(), (y - box.top).toDouble()) < grab -> 2
                        kotlin.math.hypot((x - box.left).toDouble(), (y - box.bottom).toDouble()) < grab -> 3
                        kotlin.math.hypot((x - box.right).toDouble(), (y - box.bottom).toDouble()) < grab -> 4
                        box.contains(x, y) -> 5
                        else -> 0
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = x - lx; val dy = y - ly; lx = x; ly = y
                    val min = dp(40).toFloat()
                    when (mode) {
                        1 -> { box.left = (box.left + dx).coerceAtMost(box.right - min); box.top = (box.top + dy).coerceAtMost(box.bottom - min) }
                        2 -> { box.right = (box.right + dx).coerceAtLeast(box.left + min); box.top = (box.top + dy).coerceAtMost(box.bottom - min) }
                        3 -> { box.left = (box.left + dx).coerceAtMost(box.right - min); box.bottom = (box.bottom + dy).coerceAtLeast(box.top + min) }
                        4 -> { box.right = (box.right + dx).coerceAtLeast(box.left + min); box.bottom = (box.bottom + dy).coerceAtLeast(box.top + min) }
                        5 -> box.offset(dx, dy)
                    }
                    v.invalidate()
                }
                MotionEvent.ACTION_UP -> {
                    val tap = kotlin.math.hypot((x - downX).toDouble(), (y - downY).toDouble()) < dp(10) && ev.eventTime - downAt < 400
                    if (tap) ReadAloudText.atPoint(list, x.toInt(), y.toInt())?.let { p -> removePicker(); start(listOf(p)) }
                }
            }
            true
        }
        root.addView(canvasView, android.widget.FrameLayout.LayoutParams(-1, -1))
        val tip = TextView(ctx).apply {
            text = "Drag the box over what you want read, or tap one message to read only that."
            setTextColor(Color.rgb(15, 25, 35)); textSize = 14.5f; setPadding(dp(14), dp(10), dp(14), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(Color.WHITE) }
        }
        root.addView(tip, android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(dp(20), dp(60), dp(20), 0) })
        val buttons = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(Button(ctx).apply { text = "Cancel"; isAllCaps = false; setOnClickListener { removePicker() } }, LinearLayout.LayoutParams(0, dp(52), 1f))
        buttons.addView(Button(ctx).apply {
            text = "🔊 Read this part"; isAllCaps = false
            setOnClickListener {
                val chosen = ReadAloudText.inBox(list, box.left.toInt(), box.top.toInt(), box.right.toInt(), box.bottom.toInt())
                if (chosen.isEmpty()) Toast.makeText(ctx, "No text inside the box – move or widen it.", Toast.LENGTH_SHORT).show()
                else { removePicker(); start(chosen) }
            }
        }, LinearLayout.LayoutParams(0, dp(52), 1.5f).apply { leftMargin = dp(10) })
        root.addView(buttons, android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { setMargins(dp(16), 0, dp(16), dp(24)) })
        val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type(),
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        try { wm.addView(root, lp); picker = root } catch (_: Exception) { toast("SINNOGRAM needs 'Display over other apps' for Read aloud.") }
    }

    private fun removePicker() { picker?.let { try { wm.removeView(it) } catch (_: Exception) { } }; picker = null }
}
