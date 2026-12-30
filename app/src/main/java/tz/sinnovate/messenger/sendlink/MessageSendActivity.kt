/*
 * File: MessageSendActivity.kt
 * Purpose: SIN-A30 (B19) – shows a message that came by a link (from SVT) and sends it only after you press Send.
 * What it does: One message at a time: the number, the name you saved for it, the whole text, which WhatsApp, then the button Send. It says
 *               plainly that any app or page can open such a link. Locked phone, accessibility off, SINNOGRAM locked with your PIN or other
 *               work going on: it says so and the message waits. After the try it says Sent, Not sent or Not certain. This screen is closed
 *               to other apps; only MessageLinkActivity and the row "Messages to send" open it.
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageSendActivity : LookActivity() {

    companion object {
        const val TITLE = "Messages to send"
        private const val ID = "id"
        private const val WHY = "why"
        private const val RESULT = "result"

        fun open(ctx: Context, id: String = "", why: String = "", result: String = "") {
            val i = Intent(ctx, MessageSendActivity::class.java).putExtra(ID, id).putExtra(WHY, why).putExtra(RESULT, result)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private lateinit var prefs: Prefs
    private val main = Handler(Looper.getMainLooper())
    private var id = ""
    private var why = ""
    private var result = ""
    private var shownAt = 0L
    private var state: TextView? = null
    private val tick = object : Runnable {
        override fun run() {
            state?.text = CustomerSender.status
            if (MessageSender.running || CustomerSender.running) main.postDelayed(this, 1000L) else build()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        take(intent)
        savedInstanceState?.let { id = it.getString(ID, id); why = it.getString(WHY, why); result = it.getString(RESULT, result) }
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); take(i) }
    private fun take(i: Intent) { id = i.getStringExtra(ID) ?: ""; why = i.getStringExtra(WHY) ?: ""; result = i.getStringExtra(RESULT) ?: "" }

    override fun onSaveInstanceState(b: Bundle) {
        super.onSaveInstanceState(b)
        b.putString(ID, id); b.putString(WHY, why); b.putString(RESULT, result)
    }

    override fun onResume() { super.onResume(); shownAt = SystemClock.uptimeMillis(); build() }
    override fun onPause() { main.removeCallbacks(tick); super.onPause() }

    private fun say(s: String, bold: Boolean = false, color: Int = UiKit.INK, scale: Float = 1f) = UiKit.label(this, s, scale, bold, color)
    private fun time(t: Long) = SimpleDateFormat("d MMM, HH:mm", Locale.ENGLISH).format(Date(t))

    // [P001] The screen
    private fun build() {
        main.removeCallbacks(tick)
        state = null
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { finish() }, showGear = false)
        if (prefs.locked) {
            // SINNOGRAM's own PIN: neither the number nor the words are shown
            val k = UiKit.card(this)
            k.addView(say("SINNOGRAM is locked with your PIN. The message waits.", true))
            k.addView(UiKit.button(this, "Unlock SINNOGRAM") { ProfileActivity.open(this) })
            c.addView(k)
            return
        }
        if (why.isNotEmpty()) c.addView(UiKit.card(this, "This link was refused").apply { addView(say(why)); addView(say("Nothing was sent.", true)) })
        if (result.isNotEmpty()) c.addView(UiKit.card(this, "What happened").apply { addView(say(result, true)) })
        val l = MessageBox.list(this)
        val it = l.firstOrNull { m -> m.id == id } ?: l.firstOrNull()
        if (it == null) { c.addView(UiKit.card(this).apply { addView(say("No message is waiting.")) }); return }
        one(c, it)
        val rest = l.filter { m -> m.id != it.id }
        if (rest.isEmpty()) return
        val w = UiKit.card(this, "Also waiting (${rest.size})")
        rest.forEach { m ->
            w.addView(UiKit.button(this, MessageLinkRules.show(m.number) + "\n" + m.text.take(60).replace('\n', ' ') + if (m.text.length > 60) "…" else "", primary = false) {
                id = m.id; why = ""; result = ""; shownAt = SystemClock.uptimeMillis(); build()
            })
        }
        c.addView(w)
    }

    // [P002] One message: to whom, the whole text, and the buttons under it
    private fun one(c: LinearLayout, m: MessageBox.Item) {
        val busy = MessageSender.running || CustomerSender.running
        val to = UiKit.card(this, "To")
        to.addView(say(MessageLinkRules.show(m.number), true, scale = 1.35f))
        val name = MessageSender.savedName(this, m.number)
        to.addView(say(if (name.isEmpty()) "This number has no name on this phone." else "On this phone: $name", color = UiKit.MUTED, scale = 0.9f))
        c.addView(to)

        val t = UiKit.card(this, "The whole message")
        t.addView(say(m.text).apply { setTextIsSelectable(true) })
        t.addView(say("${m.text.length} characters · came ${time(m.at)}", color = UiKit.MUTED, scale = 0.85f))
        c.addView(t)

        val s = UiKit.card(this)
        s.addView(say("A link asked SINNOGRAM to send this. Any app or web page can open such a link. Check the number and the words first.", scale = 0.9f))
        val again = MessageBox.sentBefore(this, m.number, m.text)
        if (again > 0) s.addView(say("You already sent these same words to this number: ${time(again)}.", true, Look.warnText))
        if (m.state == MessageBox.UNSURE) s.addView(say("Not certain whether it went. ${m.note} Look in the chat before you send it again.", true, Look.warnText))
        else if (m.note.isNotEmpty()) s.addView(say("Not sent. ${m.note}", true, Look.redText))

        if (busy) {
            state = say(CustomerSender.status, true).also { v -> s.addView(v) }
            s.addView(UiKit.button(this, "Stop", primary = false) { CustomerSender.stopNow() })
            main.postDelayed(tick, 1000L)
        } else if (WaAccessibilityService.instance == null) {
            s.addView(say("SINNO accessibility is off, so SINNOGRAM cannot press Send in WhatsApp. The message waits here.", true, Look.redText))
            s.addView(UiKit.button(this, "Turn on SINNO accessibility") {
                try { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (_: Exception) { Toast.makeText(this, "Open Settings, Accessibility, SINNO", Toast.LENGTH_LONG).show() }
            })
        } else {
            val app = MessageSender.appName(this, m.number)
            if (app.isEmpty()) s.addView(say("WhatsApp is not on this phone. The message waits here.", true, Look.redText))
            else sendWith(s, m, app)
        }
        if (!busy) s.addView(UiKit.button(this, "Do not send: delete it", primary = false) {
            AlertDialog.Builder(this).setTitle("Delete this message?").setMessage("It will not be sent to ${MessageLinkRules.show(m.number)}.")
                .setPositiveButton("Delete it") { _, _ -> MessageBox.delete(this, m.id); why = ""; result = "Deleted. Nothing was sent."; build() }
                .setNegativeButton("Keep it", null).show()
        })
        c.addView(s)
    }

    // Which WhatsApp, and the one button that sends
    private fun sendWith(s: LinearLayout, m: MessageBox.Item, app: String) {
        s.addView(say("It goes from $app.", color = UiKit.MUTED, scale = 0.9f))
        val b = UiKit.button(this, "Send to ${MessageLinkRules.show(m.number)}") { send(m) }
        b.filterTouchesWhenObscured = true      // a press through a window of another app does not count
        InfoMode.mark(b, "ms_send")
        s.addView(b)
    }

    // [P003] The only place that starts a sending
    private fun send(m: MessageBox.Item) {
        if (InfoMode.on) return
        // a link can open this screen under a finger that is already on its way down
        if (SystemClock.uptimeMillis() - shownAt < 800L) return
        why = ""; result = ""
        MessageSender.start(this, m)?.let { result = "Not sent. $it The message waits." }
        build()
    }
}
