/*
 * File: CarouselCampaignsActivity.kt
 * Purpose: SIN-174 (A089) – the "📲 WhatsApp carousel campaigns" screen (Posts page → 📲 Carousel campaigns).
 * What it does: - Shows every campaign from the campaign engine: title, Meta approval (APPROVED / PENDING / REJECTED),
 *                 status, who receives it, when, sent · failed · queued · clicks.
 *               - Per campaign: Send now, Schedule (date + time pickers, East Africa Time), Switch automatic ON,
 *                 Pause, Send to Meta for approval – each asks "Are you sure?" first.
 *               - ↻ Refresh and "Check approvals & send queue now".
 *               - ⚙ (top bar): campaign server address (default https://jazapepmis.svt.ac.tz) and the campaign key.
 *               - "Design a new campaign" opens svt.ac.tz › Admin › WhatsApp in the browser (images and cards are
 *                 designed there or on jazapepmis.svt.ac.tz/campaigns.php).
 * Created: 2026-12-18 (A089)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

class CarouselCampaignsActivity : Activity() {

    companion object {
        fun open(ctx: Context) {
            val i = Intent(ctx, CarouselCampaignsActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private var list: LinearLayout? = null
    private var status: TextView? = null
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)
    private fun say(s: String, bad: Boolean = false) {
        status?.text = s
        status?.setTextColor(if (bad) 0xFFB91C1C.toInt() else UiKit.GREEN_DARK)
    }

    // [P001] the screen
    private fun build() {
        val c = UiKit.screen(this, "WhatsApp carousel campaigns", onGear = { settings() }, onBack = { finish() })
        val top = UiKit.card(this, "Swipe-card messages", "📲")
        top.addView(muted("Messages with 2–10 picture cards and a \"Pata Maelezo Zaidi\" button, sent from the " +
            "WhatsApp Cloud API number to JAZAPEPMIS users and svt.ac.tz students who opted in."))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(UiKit.button(this, "↻ Refresh", primary = false) { load() })
        row.addView(UiKit.button(this, "Check approvals & send queue", primary = false) { doAction("run", JSONObject(), "Engine run") })
        top.addView(row)
        top.addView(UiKit.button(this, "✎ Design a new campaign (svt.ac.tz)", primary = false) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.svt.ac.tz/admin/whatsapp"))) } catch (_: Exception) { }
        })
        status = muted("")
        top.addView(status)
        c.addView(top)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(list)
        load()
    }

    private fun key() = prefs.campaignApiKey
    private fun base() = prefs.campaignEngineUrl.ifBlank { CarouselCampaigns.DEFAULT_URL }

    // [P002] load the list in the background
    private fun load() {
        if (busy) return
        busy = true; say("Loading…")
        Thread {
            val r = CarouselCampaigns.call(base(), key(), "list")
            main.post {
                busy = false
                if (isFinishing) return@post
                if (!r.ok) { say(r.error, true); return@post }
                val rows = CarouselCampaigns.parseList(r.data)
                say(if (rows.isEmpty()) "No campaigns yet – design one on svt.ac.tz › Admin › WhatsApp." else "${rows.size} campaigns")
                show(rows)
            }
        }.start()
    }

    // [P003] one card per campaign
    private fun show(rows: List<CarouselCampaigns.Campaign>) {
        val box = list ?: return
        box.removeAllViews()
        for (k in rows) {
            val card = UiKit.card(this, "#${k.id} ${k.title}", if (k.approval == "APPROVED") "✅" else if (k.approval == "PENDING") "⏳" else "📝")
            card.addView(UiKit.label(this, "Meta: ${k.approval} · ${k.status} · ${k.brand} · ${k.cards} cards", 0.9f))
            if (k.reason.isNotBlank()) card.addView(UiKit.label(this, k.reason, 0.85f, false, 0xFFB91C1C.toInt()))
            card.addView(muted(k.audience + " · " + (if (k.mode == "event") "Automatic: ${k.trigger}" else CarouselCampaigns.eat(k.sendAt))))
            card.addView(muted("Sent ${k.sent} · failed ${k.failed} · queued ${k.queued} · clicks ${k.clicks}"))
            val acts = CarouselCampaigns.actionsFor(k)
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fun add(label: String, onClick: () -> Unit) { r.addView(UiKit.button(this, label, primary = r.childCount == 0, onClick = onClick)) }
            val id = JSONObject().put("id", k.id)
            if ("submit" in acts) add("Send to Meta") { confirm("Send \"${k.title}\" to Meta for approval?") { doAction("submit", id, "Sent to Meta") } }
            if ("send" in acts) add("Send now") { confirm("Send \"${k.title}\" now to everyone in its audience who opted in?") { doAction("send", id, "Sending") } }
            if ("schedule" in acts) add("Schedule") { pickTime { at -> confirm("Send \"${k.title}\" on $at EAT?") { doAction("send", JSONObject().put("id", k.id).put("at", at), "Scheduled for $at EAT") } } }
            if ("auto_on" in acts) add("Automatic ON") { confirm("Switch automatic sending on for \"${k.title}\"?") { doAction("send", id, "Automatic ON") } }
            if ("pause" in acts) add("Pause") { confirm("Pause \"${k.title}\"?") { doAction("pause", id, "Paused") } }
            if (r.childCount > 0) card.addView(r)
            box.addView(card)
        }
    }

    private fun confirm(q: String, yes: () -> Unit) {
        AlertDialog.Builder(this).setMessage(q).setPositiveButton("Yes") { _, _ -> yes() }.setNegativeButton("Cancel", null).show()
    }

    // date + time in East Africa Time → "YYYY-MM-DD HH:MM"
    private fun pickTime(done: (String) -> Unit) {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Dar_es_Salaam"))
        DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, h, min ->
                done(String.format(java.util.Locale.US, "%04d-%02d-%02d %02d:%02d", y, m + 1, d, h, min))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    // [P004] run one action, then reload
    private fun doAction(action: String, body: JSONObject, okText: String) {
        if (busy) return
        busy = true; say("Working…")
        Thread {
            val r = CarouselCampaigns.call(base(), key(), action, body)
            main.post {
                busy = false
                if (isFinishing) return@post
                if (r.ok) { say("✓ $okText"); load() } else say(r.error, true)
            }
        }.start()
    }

    // [P005] ⚙ server address + key
    private fun settings() {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; val p = UiKit.dp(this@CarouselCampaignsActivity, 16); setPadding(p, p, p, 0) }
        wrap.addView(muted("Campaign server"))
        val url = UiKit.input(this, CarouselCampaigns.DEFAULT_URL, base())
        wrap.addView(url)
        wrap.addView(muted("Campaign key (campaign_api_key in the server's config.php)"))
        val k = UiKit.input(this, "Paste the key", key(), secret = true)
        wrap.addView(k)
        AlertDialog.Builder(this).setTitle("Campaign settings").setView(wrap)
            .setPositiveButton("Save") { _, _ ->
                prefs.campaignEngineUrl = url.text.toString().trim().ifBlank { CarouselCampaigns.DEFAULT_URL }
                prefs.campaignApiKey = k.text.toString().trim()
                load()
            }.setNegativeButton("Cancel", null).show()
    }
}
