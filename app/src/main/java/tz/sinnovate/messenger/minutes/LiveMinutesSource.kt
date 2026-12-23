/*
 * File: LiveMinutesSource.kt
 * Purpose: IN-002 – live reader/writer for the AI Inbox minute sheet, disabled until a deployment exists.
 * What it does: configured() is true only when a build has an Apps Script web-app link and secret from the
 *               environment (never from source). load / append / close refuse while
 *               MinutesInboxSources.LIVE_CONNECTION_ENABLED is false. The parser accepts the IN-002 minute
 *               columns and refuses the original Inbox ID layout so those rows stay untouched.
 *               Old minutes are never edited: a reply or a close is always a new appended row.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object LiveMinutesSource : MinutesInboxSource {

    fun url(): String = BuildConfig.MINUTES_URL.trim()
    private fun token(): String = BuildConfig.MINUTES_TOKEN.trim()
    fun configured(): Boolean = url().startsWith("https://") && token().isNotEmpty()

    override fun load(ctx: Context): MinutesInbox.Snapshot {
        refuseIfOff()
        val body = JSONObject().put("token", token()).put("action", "list")
        val text = post(body)
        val o = JSONObject(text)
        if (!o.optBoolean("ok")) throw IllegalStateException(o.optString("error", "Live inbox read failed"))
        val csv = o.optString("csv")
        val table = MinutesInbox.parseCsv(csv)
        val (minutes, note) = MinutesInbox.minutesFromTable(table)
        val threads = MinutesInbox.group(minutes)
        return MinutesInbox.Snapshot(threads, "AI Inbox sheet", live = true, note = note)
    }

    override fun appendMinute(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot {
        refuseIfOff()
        post(minuteJson("append", threadKey, minute))
        return load(ctx)
    }

    override fun closeThread(ctx: Context, threadKey: String, minute: MinutesInbox.Minute): MinutesInbox.Snapshot {
        refuseIfOff()
        post(minuteJson("append", threadKey, minute))
        return load(ctx)
    }

    private fun refuseIfOff() {
        if (!MinutesInboxSources.LIVE_CONNECTION_ENABLED) {
            throw IllegalStateException("Live connection is disabled")
        }
        if (!configured()) throw IllegalStateException("Live connection is not set up in this build")
    }

    private fun minuteJson(action: String, threadKey: String, m: MinutesInbox.Minute) = JSONObject()
        .put("token", token())
        .put("action", action)
        .put("thread", threadKey)
        .put("subject", m.subject)
        .put("minute", m.minuteNo)
        .put("at", m.at)
        .put("from", m.from)
        .put("to", m.to)
        .put("message", m.message)
        .put("nextActor", m.nextActor)
        .put("nextAction", m.nextAction)
        .put("status", m.status)
        .put("source", m.sourceLink)
        .put("implementer", m.implementer)

    // Same redirect handling as the other Apps Script receivers: POST may answer 302, then GET the Location.
    private fun post(body: JSONObject): String {
        var u = url()
        var post = true
        repeat(4) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 30_000
                if (post) {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                } else requestMethod = "GET"
            }
            try {
                val code = c.responseCode
                if (code in 301..308) {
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

    // Used by tests and by a future live build: turn a CSV dump into threads without writing anything.
    fun snapshotFromCsv(csv: String): MinutesInbox.Snapshot {
        val (minutes, note) = MinutesInbox.minutesFromTable(MinutesInbox.parseCsv(csv))
        return MinutesInbox.Snapshot(MinutesInbox.group(minutes), "AI Inbox sheet", live = true, note = note)
    }
}
