/*
 * File: ProjectSheets.kt
 * Purpose: SIN-A08.01 / .05 – reads the project sheets live and writes Ismail's answers back into them.
 * What it does: Talks to Ismail's own Apps Script web app (tools/apps-script/ProjectSheets.gs), which opens the project
 *               sheets. What is read stays in memory only: the sheets are the single source of truth and no copy is
 *               saved on the phone. The link and secret come from one connection code that Ismail pastes on the phone;
 *               they are kept encrypted and are left out of every backup. They are never built into the app, because
 *               the app file is public. Writing additionally requires a verified owner Google session.
 *               A retried answer carries the same client id, so it is never written twice.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-27 (B08): approve from SINNOGRAM (SIN-A13) – a Google sign-in token (memory only, about one hour) goes
 *          with the board read and every save; the script checks it with Google. canWrite now also stays on after a
 *          successful sign-in, so the buttons show; each save then renews the token and asks for the fingerprint or PIN.
 * Changed: 2026-12-25 (B05): ticks one of Ismail's own assignments (SIN-A08.07); the saved code can be shown only as dots.
 * Changed: 2026-12-25 (B04): also reads the Project Checklist (SIN-A08.06).
 */
package tz.sinnovate.messenger

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

object ProjectSheets {
    const val FILE = "sinno_project_sheets"       // excluded in backup_rules.xml and data_extraction_rules.xml
    private const val FRESH_MS = 5 * 60_000L
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    @Volatile var canWrite = false
        private set
    // B08 (SIN-A13): Google sign-in for the owner
    @Volatile var signInClient = ""               // the Web client ID the script names ("" = script not set up for it)
        private set
    @Volatile var atomic = false                  // the script can save a decision and its minute together
        private set
    @Volatile var signInError = ""
        private set
    @Volatile private var idToken = ""
    fun freshToken(): String? = idToken.takeIf { it.isNotBlank() && Jwt.exp(it) - 120 > System.currentTimeMillis() / 1000 }
    fun signedInAs(): String = Jwt.email(idToken)
    private fun remembered(ctx: Context) = try { store(ctx).getBoolean("owner_google", false) } catch (_: Exception) { false }
    private fun remember(ctx: Context, on: Boolean) { try { store(ctx).edit().putBoolean("owner_google", on).apply() } catch (_: Exception) { } }
    fun useToken(ctx: Context, token: String) { idToken = token; signInError = ""; remember(ctx, true) }
    fun forgetSignIn(ctx: Context, why: String) { idToken = ""; signInError = why; remember(ctx, false); canWrite = false; changed() }
    class SignInNeeded(msg: String) : IllegalStateException(msg)

    @Volatile var canTick = false                 // the connection script knows how to tick (its B05 version)
        private set
    @Volatile var ticking: ProjectBoard.Step? = null
        private set
    @Volatile var board: ProjectBoard.Board? = null
        private set
    @Volatile var loading = false
        private set
    @Volatile var error = ""
        private set
    private val watchers = CopyOnWriteArrayList<() -> Unit>()

    fun watch(f: () -> Unit) { watchers.addIfAbsent(f) }
    fun unwatch(f: () -> Unit) { watchers.remove(f) }
    private fun changed() = main.post { watchers.forEach { it() } }

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Dar_es_Salaam") }.format(Date())

    fun needs(): List<Pair<ProjectBoard.Item, ProjectBoard.Need>> = board?.needs(today()) ?: emptyList()
    fun mine(): List<Pair<ProjectBoard.Project, ProjectBoard.Step>> = board?.mine() ?: emptyList()

    // ---- the connection code: <web app link>#<secret> ----
    private fun store(ctx: Context) = EncryptedSharedPreferences.create(
        FILE, MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC), ctx.applicationContext,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)

    @Volatile private var code: String? = null
    private fun code(ctx: Context): String = code ?: (try { store(ctx).getString("code", "") ?: "" } catch (_: Exception) { "" }).also { code = it }

    fun connected(ctx: Context): Boolean = validCode(code(ctx))

    fun validCode(s: String): Boolean =
        Regex("^https://script\\.google\\.com/macros/s/[A-Za-z0-9_-]+/exec#[A-Za-z0-9_-]{24,}$").matches(s.trim())

    fun connect(ctx: Context, s: String): Boolean {
        if (!validCode(s)) return false
        return try {
            if (!store(ctx).edit().putString("code", s.trim()).commit()) return false
            code = s.trim(); board = null; canWrite = false; error = ""
            changed(); true
        } catch (_: Exception) { false }
    }

    fun disconnect(ctx: Context) {
        try { store(ctx).edit().remove("code").commit() } catch (_: Exception) { }
        code = ""; board = null; canWrite = false; error = ""
        idToken = ""; remember(ctx, false)
        changed()
    }

    // ---- reading ----
    fun refreshIfOld(ctx: Context) {
        val b = board
        if (b == null && error.isNotEmpty()) return            // a failed read waits for Try again or the timed check
        if (b == null || System.currentTimeMillis() - b.readAt > FRESH_MS) refresh(ctx)
    }

    fun refresh(ctx: Context) {
        if (loading || !connected(ctx)) return
        val app = ctx.applicationContext
        loading = true; error = ""
        changed()
        io.execute { try { load(app) } catch (_: Exception) { } }
    }

    // Blocking read (also used by the timed check)
    fun load(ctx: Context): ProjectBoard.Board {
        loading = true
        try {
            val before = code(ctx)
            val tok = freshToken()
            val o = call(ctx, JSONObject().put("action", "board").apply { if (tok != null) put("idToken", tok) })
            if (before != code(ctx)) throw IllegalStateException("The connection changed; read again")
            val b = ProjectBoard.merge(board, parse(o, System.currentTimeMillis()))
            signInClient = o.optString("signIn"); atomic = o.optBoolean("atomic", false)
            if (tok != null && !o.optBoolean("canWrite", false)) {          // Google or the script refused this sign-in
                idToken = ""; remember(ctx, false); signInError = o.optString("signInError").ifBlank { "The sheet did not accept this Google sign-in" }
            }
            // after a good sign-in the buttons stay; each save renews the token and the script checks it again
            canWrite = o.optBoolean("canWrite", false) || (remembered(ctx) && atomic && signInClient.isNotBlank())
            board = b; canTick = o.optBoolean("canTick", false); error = ""
            return b
        } catch (e: Exception) {
            canWrite = false; error = plain(e)
            throw e
        } finally { loading = false; changed() }
    }

    fun parse(o: JSONObject, now: Long): ProjectBoard.Board {
        val ps = o.optJSONArray("projects") ?: JSONArray()
        return ProjectBoard.Board((0 until ps.length()).map { n ->
            val p = ps.getJSONObject(n)
            val key = p.optString("key")
            val minutes = list(p, "minutes").map { m ->
                m.optString("thread") to ProjectBoard.Minute(m.optInt("no"), m.optString("at"), m.optString("from"), m.optString("to"),
                    m.optString("text"), m.optString("kind"), m.optString("next"))
            }.groupBy({ it.first }, { it.second })
            val log = list(p, "log").map { r -> item(key, r, minutes[r.optString("id")].orEmpty()) }
            val known = log.map { it.id }.toSet()
            // threads started from the phone have minutes but no assignment row
            val started = minutes.filterKeys { it.isNotBlank() && it !in known }.map { (id, ms) ->
                item(key, JSONObject().put("id", id).put("scope", ms.first().text).put("ai", ms.last().next)
                    .put("status", "Open").put("approval", "Not needed"), ms)
            }
            val rules = list(p, "rules").map { ProjectBoard.Rule(it.optString("id"), it.optString("topic"), it.optString("text")) }
            val steps = list(p, "steps").map { ProjectBoard.Step(it.optString("milestone"), it.optString("title"), it.optString("who"),
                it.optString("start"), it.optString("end"), it.optBoolean("done"), it.optString("note")) }
            ProjectBoard.Project(key, p.optString("name").ifBlank { key }, p.optString("url"), p.optBoolean("ok"), p.optString("error"),
                now, started + log, rules, steps)
        }, now)
    }

    private fun list(o: JSONObject, name: String): List<JSONObject> {
        val a = o.optJSONArray(name) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
    }

    private fun item(project: String, r: JSONObject, minutes: List<ProjectBoard.Minute>) = ProjectBoard.Item(
        project, r.optString("id"), r.optString("req"), r.optString("scope"), r.optString("ai"), r.optString("capability"),
        r.optString("why"), r.optString("blockers"), r.optString("criteria"), r.optString("due"), r.optString("status"),
        r.optString("evidence"), r.optString("outcome"), r.optString("reviewer"), r.optString("decision"), r.optString("next"),
        r.optString("approval"), r.optString("receiptStatus"), r.optString("receipt"), minutes)

    // ---- writing: kind = Approved, Rejected, Accepted, Answer or New thread ----
    fun send(ctx: Context, project: String, thread: String, kind: String, text: String, next: String, clientId: String,
             expectedStatus: String, expectedApproval: String, idToken: String, done: (String?) -> Unit) {
        val app = ctx.applicationContext
        if (!canWrite) {
            main.post { done("Owner Google sign-in required. Open the source sheet to record your decision") }
            return
        }
        io.execute {
            val err = try {
                if (!canWrite) throw IllegalStateException("Owner Google sign-in required. Refresh or open the source sheet")
                call(app, JSONObject().put("action", "minute").put("project", project).put("thread", thread).put("kind", kind)
                    .put("text", text).put("next", next).put("client", clientId).put("version", BuildConfig.VERSION_NAME)
                    .put("expectedStatus", expectedStatus).put("expectedApproval", expectedApproval)
                    .apply { if (idToken.isNotBlank()) put("idToken", idToken) })
                null
            } catch (e: SignInNeeded) { forgetSignIn(app, e.message.orEmpty()); plain(e) } catch (e: Exception) { plain(e) }
            if (err == null) try { load(app) } catch (_: Exception) { }
            main.post { done(err) }
        }
    }

    // ---- B11 (SIN-A18): a note of SINNONOTE becomes a new thread; the script gives it its number. Same words, same client id: never written twice ----
    fun startThread(ctx: Context, project: String, text: String, next: String, clientId: String, idToken: String, done: (thread: String?, error: String?) -> Unit) {
        val app = ctx.applicationContext
        io.execute {
            var thread: String? = null
            var err: String? = null
            try {
                if (!canWrite) throw IllegalStateException("Owner Google sign-in required")
                val o = call(app, JSONObject().put("action", "minute").put("project", project).put("thread", "").put("kind", "New thread")
                    .put("text", text).put("next", next).put("client", clientId).put("version", BuildConfig.VERSION_NAME)
                    .apply { if (idToken.isNotBlank()) put("idToken", idToken) })
                thread = o.optString("thread").ifBlank { null }
                if (thread == null) err = "The sheet gave no number. Look in its Minutes before you send again"
            } catch (e: SignInNeeded) { forgetSignIn(app, e.message.orEmpty()); err = plain(e) } catch (e: Exception) { err = plain(e) }
            if (thread != null) try { load(app) } catch (_: Exception) { }
            main.post { done(thread, err) }
        }
    }

    // ---- ticking one of his own assignments: only Done and its date, in the Project Checklist sheet ----
    fun tick(ctx: Context, p: ProjectBoard.Project, s: ProjectBoard.Step, done: (String?) -> Unit) {
        if (ticking != null || !s.mine) return
        val app = ctx.applicationContext
        ticking = s; changed()
        io.execute {
            val err = try {
                call(app, JSONObject().put("action", "tick").put("project", p.key).put("milestone", s.milestone).put("title", s.title))
                board = board?.ticked(p.key, s)          // shown at once, because the sheet has confirmed it
                null
            } catch (e: Exception) { plain(e) }
            ticking = null; changed()
            main.post { done(err) }
            if (err == null) try { load(app) } catch (_: Exception) { }
        }
    }

    private fun plain(e: Exception): String = when (e) {
        is java.net.UnknownHostException, is java.net.ConnectException -> "No internet right now"
        is java.net.SocketTimeoutException -> "Google took too long to answer"
        else -> e.message?.take(160) ?: "Could not reach the sheets"
    }

    // Apps Script answers a POST with a redirect that is followed with a GET (same as the other receivers)
    private fun call(ctx: Context, body: JSONObject): JSONObject {
        val c0 = code(ctx)
        if (!validCode(c0)) throw IllegalStateException("The project sheets are not connected on this phone")
        body.put("token", c0.substringAfter('#'))
        var u = c0.substringBefore('#')
        var post = true
        repeat(5) {
            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 90_000
                requestMethod = if (post) "POST" else "GET"
                if (post) { doOutput = true; setRequestProperty("Content-Type", "application/json; charset=utf-8") }
            }
            try {
                if (post) c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val rc = c.responseCode
                if (rc in 300..399) {
                    val to = URL(URL(u), c.getHeaderField("Location") ?: throw IllegalStateException("Google sent an empty redirect"))
                    if (to.protocol != "https" || !(to.host == "script.google.com" || to.host.endsWith(".googleusercontent.com")))
                        throw IllegalStateException("The connection needs to be set up again: Google asks for a sign-in")
                    u = to.toString(); post = false
                    return@repeat
                }
                val text = (if (rc in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                if (rc !in 200..299) throw IllegalStateException("Google answered with error $rc")
                val o = try { JSONObject(text) } catch (_: Exception) { throw IllegalStateException("The web app did not answer as expected") }
                if (!o.optBoolean("ok") && o.optBoolean("signIn")) throw SignInNeeded(o.optString("error").ifBlank { "Owner Google sign-in required" })
                if (!o.optBoolean("ok")) throw IllegalStateException(when (o.optString("error")) {
                    "unauthorized" -> "The connection code is no longer accepted. Paste a new one"
                    else -> o.optString("error").ifBlank { "The sheet refused" }
                })
                return o
            } finally { c.disconnect() }
        }
        throw IllegalStateException("Google redirected too many times")
    }
}
