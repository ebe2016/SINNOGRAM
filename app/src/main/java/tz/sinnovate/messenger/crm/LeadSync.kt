/*
 * File: crm/LeadSync.kt
 * Purpose: SIN-175.05 – copy the CRM leads to the owner's private Google Sheet, and the Leads settings.
 * What it does: Keeps the Leads settings in files/crm_leads_sync.json (capture on/off, the Apps Script web-app link and
 *               its secret, last result). After a lead changes, sends the leads not yet copied to the web app
 *               (tools/apps-script/LeadsSheet.gs) on a background thread; the web app upserts one row per lead in the
 *               owner's Sheet. Off until a link and secret are set; the list on the phone works without it.
 *               Nothing is sent to customers from here.
 * Created: 2026-12-18 (SIN-175, A089)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object LeadSync {

    const val FILE = "crm_leads_sync.json"
    private val lock = Any()
    @Volatile private var running = false

    // [m_crm_LeadSync_P001] Settings file (a broken file reads as the defaults)
    private fun read(ctx: Context): JSONObject = synchronized(lock) {
        try { JSONObject(File(ctx.applicationContext.filesDir, FILE).takeIf { it.exists() }?.readText() ?: "{}") }
        catch (_: Exception) { JSONObject() }
    }

    private fun write(ctx: Context, change: (JSONObject) -> Unit) = synchronized(lock) {
        val o = read(ctx)
        change(o)
        File(ctx.applicationContext.filesDir, FILE).writeText(o.toString())
    }

    // [m_crm_LeadSync_P002] SIN-175.01 capture switch – on by default (leads stay on this phone)
    fun capture(ctx: Context): Boolean = read(ctx).optBoolean("capture", true)
    fun setCapture(ctx: Context, on: Boolean) = write(ctx) { it.put("capture", on) }

    fun url(ctx: Context): String = read(ctx).optString("url").trim()
    fun token(ctx: Context): String = read(ctx).optString("token").trim()
    fun configured(ctx: Context): Boolean = url(ctx).startsWith("https://") && token(ctx).isNotEmpty()
    fun setLink(ctx: Context, url: String, token: String) = write(ctx) { it.put("url", url.trim()).put("token", token.trim()) }
    fun lastResult(ctx: Context): String = read(ctx).optString("last_result").ifBlank { "not connected" }

    private fun note(ctx: Context, s: String): String {
        write(ctx) { it.put("last_result", s + " · " + now()) }
        return s
    }

    private fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Dar_es_Salaam") }.format(Date())

    // [m_crm_LeadSync_P003] Send the leads not copied yet; returns a short result line
    fun sync(ctx: Context): String {
        if (!configured(ctx)) return "not connected"
        val todo = Leads.all(ctx).filter { !it.synced }
        if (todo.isEmpty()) return note(ctx, "up to date")
        val rows = JSONArray()
        todo.forEach { l ->
            rows.put(JSONObject().put("key", l.key).put("name", l.name).put("number", l.number ?: "")
                .put("status", l.status).put("topics", l.topics.joinToString(", ")).put("first", l.firstWords)
                .put("last", l.lastWords).put("created", stamp(l.createdAt)).put("lastMessage", stamp(l.lastMsgAt))
                .put("contacted", if (l.contactedAt > 0) stamp(l.contactedAt) else ""))
        }
        val body = JSONObject().put("action", "leads").put("token", token(ctx)).put("leads", rows)
            .put("device", "SINNOGRAM " + android.os.Build.MODEL).put("version", BuildConfig.VERSION_NAME)
        return try {
            val res = JSONObject(call(url(ctx), body))
            if (!res.optBoolean("ok")) note(ctx, "Sheet refused: " + res.optString("error").ifBlank { "unknown" })
            else {
                Leads.markSynced(ctx, todo.map { it.key }.toSet())
                note(ctx, "${todo.size} lead(s) copied")
            }
        } catch (e: Exception) { note(ctx, "not copied (${e.message ?: "no internet"}) – will retry") }
    }

    private fun stamp(t: Long): String = if (t <= 0) "" else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Dar_es_Salaam") }.format(Date(t))

    // [m_crm_LeadSync_P004] A quick copy on a background thread after a lead changes (one at a time)
    fun syncSoon(ctx: Context) {
        if (!configured(ctx) || running) return
        val app = ctx.applicationContext
        running = true
        Thread { try { sync(app) } catch (_: Exception) { } finally { running = false } }.start()
    }

    // [m_crm_LeadSync_P005] One HTTP call; Apps Script answers a POST with a redirect that is followed with a GET
    private fun call(start: String, json: JSONObject): String {
        var u = start
        var post = true
        repeat(4) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 60000
                requestMethod = if (post) "POST" else "GET"
                if (post) { doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8") }
            }
            try {
                if (post) c.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                if (code in 300..399) {
                    u = URL(URL(u), c.getHeaderField("Location") ?: throw IllegalStateException("redirect without a link")).toString()
                    post = false
                    return@repeat
                }
                val text = (if (code in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                if (code !in 200..299) throw IllegalStateException("HTTP $code")
                return text
            } finally { c.disconnect() }
        }
        throw IllegalStateException("too many redirects")
    }
}
