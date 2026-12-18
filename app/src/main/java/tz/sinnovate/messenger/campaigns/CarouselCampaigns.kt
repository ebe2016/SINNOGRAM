/*
 * File: CarouselCampaigns.kt
 * Purpose: SIN-A03 (A090) – WhatsApp swipe-card (carousel) campaigns from SINNOGRAM.
 * What it does: Talks to the campaign engine on jazapepmis.svt.ac.tz (campaign_api.php, header X-Campaign-Key):
 *               lists campaigns (Meta approval, status, sent / failed / queued / clicks), sends one now, schedules it
 *               (East Africa Time), switches an automatic campaign on, pauses, sends a draft to Meta for approval and
 *               runs the engine once. The same campaigns are designed on svt.ac.tz › Admin › WhatsApp or on
 *               jazapepmis.svt.ac.tz/campaigns.php. Messages go from the WhatsApp Cloud API number, only to people
 *               who opted in (JAZAPEPMIS ⚙ › WhatsApp updates, svt.ac.tz profile).
 *               The key is kept in the secure settings file (key_campaign_api), never in backups.
 * Created: 2026-12-18 (A090)
 */
package tz.sinnovate.messenger

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CarouselCampaigns {
    const val DEFAULT_URL = "https://jazapepmis.svt.ac.tz"

    data class Campaign(
        val id: Int, val title: String, val brand: String, val status: String, val approval: String,
        val reason: String, val mode: String, val audience: String, val trigger: String, val sendAt: String,
        val cards: Int, val sent: Int, val failed: Int, val queued: Int, val clicks: Int
    )

    /** Result of one call: ok + data, or a plain-words error. */
    data class Result(val ok: Boolean, val data: JSONObject?, val error: String)

    // [P001] one POST to campaign_api.php (call from a background thread)
    fun call(baseUrl: String, key: String, action: String, body: JSONObject = JSONObject()): Result {
        if (key.length < 20) return Result(false, null, "Add the campaign key in ⚙ first (same as campaign_api_key on the server).")
        return try {
            val u = baseUrl.trimEnd('/') + "/campaign_api.php?action=" + action
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 15000; readTimeout = 45000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("X-Campaign-Key", key)
            }
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            val j = try { JSONObject(txt) } catch (_: Exception) { null }
            when {
                j == null -> Result(false, null, "The campaign server answered $code.")
                j.optBoolean("ok") -> Result(true, j, "")
                code == 403 -> Result(false, j, "The campaign key is wrong – check ⚙.")
                else -> Result(false, j, j.optString("error", "Campaign server error"))
            }
        } catch (e: Exception) {
            Result(false, null, "Cannot reach the campaign server: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    // [P002] list → simple rows
    fun parseList(j: JSONObject?): List<Campaign> {
        val arr = j?.optJSONArray("campaigns") ?: JSONArray()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val n = o.optJSONObject("counts") ?: JSONObject()
            Campaign(
                o.optInt("id"), o.optString("title"), o.optString("brand"), o.optString("status"),
                o.optString("approval"), if (o.isNull("reason")) "" else o.optString("reason"), o.optString("mode"),
                o.optString("audience"), if (o.isNull("trigger")) "" else o.optString("trigger"),
                if (o.isNull("send_at")) "" else o.optString("send_at"), o.optJSONArray("cards")?.length() ?: 0,
                n.optInt("sent"), n.optInt("failed"), n.optInt("queued"), n.optInt("clicks")
            )
        }
    }

    /** Which buttons a campaign row shows (kept here so it can be tested without a phone). */
    fun actionsFor(c: Campaign): List<String> {
        val a = mutableListOf<String>()
        if (c.approval in listOf("draft", "ERROR", "REJECTED")) a += "submit"
        if (c.status != "sent" && c.approval !in listOf("ERROR", "REJECTED")) {
            if (c.mode == "manual") { a += "send"; a += "schedule" } else if (c.status != "sending") a += "auto_on"
        }
        if (c.status in listOf("scheduled", "sending")) a += "pause"
        return a
    }

    /** "2026-12-18T08:05:06+00:00" → "18 Dec 2026 11:05 EAT" (empty stays empty). */
    fun eat(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            val inF = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US)
            val out = java.text.SimpleDateFormat("d MMM yyyy HH:mm", java.util.Locale.US)
            out.timeZone = java.util.TimeZone.getTimeZone("Africa/Dar_es_Salaam")
            out.format(inF.parse(iso)!!) + " EAT"
        } catch (_: Exception) { iso }
    }
}
