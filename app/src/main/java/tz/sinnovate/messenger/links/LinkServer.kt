/*
 * File: LinkServer.kt
 * Purpose: SIN-A20 – talks to the owner's own link server (server/links/index.php) for Link tools.
 * What it does: Sends one JSON request with the secret code: save a short link, save a page of links, list
 *               the names, delete a name. Runs off the main thread and hands back the answer or a plain
 *               sentence about what went wrong. It talks only to the address the user typed in Set up, over
 *               https, and never follows a redirect.
 * Created: 2026-12-29 (B13)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object LinkServer {
    data class Row(val name: String, val kind: String, val url: String, val title: String, val note: String,
                   val items: List<Pair<String, String>>, val message: String = "")

    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun ready(ctx: Context): Boolean {
        val p = Prefs(ctx)
        return LinkRules.cleanBase(p.linkBase).isNotEmpty() && p.linkCode.length >= 16
    }

    private fun call(ctx: Context, body: JSONObject): JSONObject {
        val p = Prefs(ctx)
        val base = LinkRules.cleanBase(p.linkBase)
        if (base.isEmpty() || p.linkCode.length < 16) throw IllegalStateException("Open Set up first: the address and the code are needed.")
        body.put("code", p.linkCode)
        val c = (URL("$base/").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 20_000
            readTimeout = 30_000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val rc = c.responseCode
            val text = (if (rc in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            val o = try { JSONObject(text) } catch (_: Exception) {
                throw IllegalStateException("The link server did not answer as expected (error $rc). Check the address in Set up.")
            }
            if (!o.optBoolean("ok")) throw IllegalStateException(LinkRules.say(o.optString("error").ifBlank { "error $rc" }))
            return o
        } finally { c.disconnect() }
    }

    private fun run(ctx: Context, body: JSONObject, done: (JSONObject?, String) -> Unit) {
        val app = ctx.applicationContext
        io.execute {
            val (o, err) = try { call(app, body) to "" } catch (e: IllegalStateException) { null to (e.message ?: "It did not work") }
            catch (_: Exception) { null to "No connection to the link server. Check the internet and the address in Set up." }
            main.post { done(o, err) }
        }
    }

    fun saveLink(ctx: Context, name: String, url: String, message: String, replace: Boolean, done: (Boolean, String) -> Unit) =
        run(ctx, JSONObject().put("do", "save").put("kind", "link").put("name", name).put("url", url).put("message", message).put("replace", replace)) { o, e -> done(o != null, e) }

    fun saveTree(ctx: Context, name: String, title: String, note: String, items: List<Pair<String, String>>, message: String, replace: Boolean,
                 done: (Boolean, String) -> Unit) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("label", it.first).put("url", it.second)) }
        run(ctx, JSONObject().put("do", "save").put("kind", "tree").put("name", name).put("title", title).put("note", note)
            .put("items", arr).put("message", message).put("replace", replace)) { o, e -> done(o != null, e) }
    }

    fun delete(ctx: Context, name: String, done: (Boolean, String) -> Unit) =
        run(ctx, JSONObject().put("do", "delete").put("name", name)) { o, e -> done(o != null, e) }

    fun list(ctx: Context, done: (List<Row>?, String) -> Unit) =
        run(ctx, JSONObject().put("do", "list")) { o, e ->
            if (o == null) { done(null, e); return@run }
            val a = o.optJSONArray("rows") ?: JSONArray()
            Prefs(ctx).linkRows = a.toString()
            done(read(a), "")
        }

    // B15 (SIN-A22): the last list the server gave, so that the links stay in sight without internet
    fun kept(ctx: Context): List<Row>? = Prefs(ctx).linkRows.takeIf { it.isNotBlank() }?.let { try { read(JSONArray(it)) } catch (_: Exception) { null } }

    private fun read(a: JSONArray): List<Row> {
            val rows = ArrayList<Row>()
            for (i in 0 until a.length()) {
                val r = a.optJSONObject(i) ?: continue
                val its = ArrayList<Pair<String, String>>()
                val ia = r.optJSONArray("items") ?: JSONArray()
                for (k in 0 until ia.length()) ia.optJSONObject(k)?.let { its.add(it.optString("label") to it.optString("url")) }
                rows.add(Row(r.optString("name"), r.optString("kind", "link"), r.optString("url"), r.optString("title"), r.optString("note"), its, r.optString("message")))
            }
            return rows
    }
}
