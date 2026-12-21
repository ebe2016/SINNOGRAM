/*
 * File: InstructionRegister.kt
 * Purpose: LRN-01.01–LRN-01.12 (SIN-CR-20261216-001, A087) – one central, persistent register of every instruction
 *          given to the AI, mirrored to the Google Sheet "SINNOGRAM — LRN-01 — AI Instruction Register" with
 *          teaching screenshots saved in Google Drive.
 * What it does:
 *   - Gives every instruction line a permanent ID (INS-0001 …, never reused – DOC-01.02) with text, scope, source
 *     (migrated / settings / screenshot / ai-rule / review-suggestion / sheet), status (approved / draft / retired),
 *     version, dates, hash and evidence link. Kept in its own private file, so app updates never touch it.
 *   - Migration (LRN-01.05): on first run every existing line of "Instructions for the AI" becomes an approved
 *     record (source "migrated"); nothing in the instructions themselves changes.
 *   - Recording (LRN-01.06): every save of the instructions (Settings, Teach from a screenshot, AI rule, Reply-review
 *     suggestion) is reconciled into the register: new lines → new approved records with their source, removed
 *     lines → retired (kept, never deleted), so all four existing channels feed one register.
 *   - Sync (LRN-01.08/.11): every 30 minutes (and after each save) pulls the sheet, merges per rule against the last
 *     synced snapshot (an edit made in the sheet wins; a change made on the phone is pushed), then pushes. A rule the owner approves in the sheet is added to the instructions; a rule set to
 *     retired in the sheet is removed; draft / suggested rows are NEVER activated (LRN-01.07). Offline → queued.
 *   - Restore (LRN-01.09): after a reinstall (empty register, default instructions) the approved rules are pulled
 *     from the sheet and become the instructions again. The link and secret come from the build (GitHub secrets
 *     SINNOGRAM_INSTRUCTION_URL / _TOKEN) so they survive a reinstall; Settings can override them.
 *   - Every agent uses the same approved rules (LRN-01.08): the replier (ChatGPT/Claude/Gemini), the pre-send gate
 *     and the post-send review all read the instructions built from this register; the Cloud API bot reads the
 *     same approved rows from the web app (?action=rules&scope=cloud-bot).
 *   - The pure rules (line split, reconcile, apply-remote) are mirrored in tools/test_instruction_register_a087.py.
 * Created: 2026-12-16 (A087)
 */
package tz.sinnovate.messenger

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object InstructionRegister {

    // [IR_P001] Sources, statuses and scopes
    const val SRC_MIGRATED = "migrated"
    const val SRC_SETTINGS = "settings"
    const val SRC_SCREENSHOT = "screenshot"
    const val SRC_AI_RULE = "ai-rule"
    const val SRC_REVIEW = "review-suggestion"
    const val SRC_SHEET = "sheet"
    const val ST_APPROVED = "approved"
    const val ST_DRAFT = "draft"
    const val ST_RETIRED = "retired"
    const val SCOPE_ALL = "all"
    const val AGENTS = "replier, pre-send gate, post-send review, cloud-bot"
    private const val FILE = "sinno_instruction_register"
    private const val WORK = "sinno_instruction_sync"
    private val lock = Any()

    data class Rule(
        val id: String, val text: String, val scope: String = SCOPE_ALL, val source: String,
        val status: String = ST_APPROVED, val version: Int = 1, val created: String, val updated: String,
        val evidence: String = "", val notes: String = ""
    )

    // ---------------- pure rules (mirrored in the Python test) ----------------

    // [IR_P002] One instruction = one non-blank line of "Instructions for the AI"
    fun lines(prompt: String): List<String> =
        prompt.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

    // [IR_P003] Text key used for matching (case, spaces and end punctuation do not matter)
    fun norm(t: String): String = t.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim().trimEnd('.', '!', ';', ' ')

    // [IR_P004] Stable short hash of the text (shown in the sheet so edits are visible)
    fun hash(t: String): String = Integer.toHexString(norm(t).hashCode())

    // [IR_P005] Next permanent ID: highest number ever issued + 1 (retired IDs are never reused)
    fun nextId(rules: List<Rule>, issued: Int): String {
        val max = maxOf(issued, rules.mapNotNull { it.id.removePrefix("INS-").toIntOrNull() }.maxOrNull() ?: 0)
        return "INS-" + String.format(Locale.US, "%04d", max + 1)
    }

    // [IR_P006] Reconcile the register with the current instructions:
    //           new line → new approved rule (source given); approved rule whose line is gone → retired.
    //           Returns the new list and the highest ID number issued.
    fun reconcile(rules: List<Rule>, prompt: String, source: String, now: String, issued: Int): Pair<List<Rule>, Int> {
        val current = lines(prompt)
        val keys = current.map { norm(it) }.toSet()
        var maxIssued = issued
        val out = rules.map { r ->
            when {
                r.status == ST_APPROVED && norm(r.text) !in keys ->
                    r.copy(status = ST_RETIRED, version = r.version + 1, updated = now, notes = "removed from the instructions")
                r.status == ST_RETIRED && norm(r.text) in keys ->
                    r.copy(status = ST_APPROVED, version = r.version + 1, updated = now, notes = "back in the instructions")
                else -> r
            }
        }.toMutableList()
        val known = out.filter { it.status != ST_DRAFT }.map { norm(it.text) }.toSet()
        current.filter { norm(it) !in known }.forEach { line ->
            val id = nextId(out, maxIssued)
            maxIssued = id.removePrefix("INS-").toInt()
            out.add(Rule(id, line, SCOPE_ALL, source, ST_APPROVED, 1, now, now))
        }
        return out to maxIssued
    }

    // [IR_P007] Apply the sheet to the instructions. Only APPROVED rows are ever added; rows retired in the sheet are
    //           removed; an approved row whose text was edited in the sheet replaces the old line. Drafts never change
    //           the instructions. Returns the new instructions text (unchanged text = nothing to do).
    fun applyRemote(prompt: String, local: List<Rule>, remote: List<Rule>): String {
        val byId = local.associateBy { it.id }
        var lines = prompt.lines().toMutableList()
        fun has(t: String) = lines.any { norm(it) == norm(t) && it.isNotBlank() }
        remote.forEach { r ->
            val old = byId[r.id]
            when (r.status) {
                ST_APPROVED -> {
                    if (old != null && norm(old.text) != norm(r.text) && has(old.text)) {
                        lines = lines.map { if (norm(it) == norm(old.text) && it.isNotBlank()) r.text else it }.toMutableList()
                    } else if (!has(r.text)) {
                        lines.add(r.text)
                    }
                }
                ST_RETIRED -> if (old != null && old.status == ST_APPROVED) {
                    lines = lines.filterNot { it.isNotBlank() && norm(it) == norm(r.text) }.toMutableList()
                }
            }
        }
        return lines.joinToString("\n").trim()
    }

    // ---------------- storage ----------------

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // [IR_P008] Load / save the register (own file: never part of a settings reset)
    fun load(ctx: Context): List<Rule> = synchronized(lock) {
        try {
            val a = JSONArray(sp(ctx).getString("rules", "[]") ?: "[]")
            (0 until a.length()).map { fromJson(a.getJSONObject(it)) }
        } catch (_: Exception) { emptyList() }
    }

    // A094: the number the next accepted rule will get (shown when a finding is sent to the Instructions Centre)
    fun nextNumber(ctx: Context): String = nextId(load(ctx), sp(ctx).getInt("issued", 0))

    private fun save(ctx: Context, rules: List<Rule>, issued: Int) = synchronized(lock) {
        val a = JSONArray(); rules.forEach { a.put(toJson(it)) }
        sp(ctx).edit().putString("rules", a.toString()).putInt("issued", issued).putBoolean("dirty", true).commit()
    }

    fun toJson(r: Rule): JSONObject = JSONObject().put("id", r.id).put("text", r.text).put("scope", r.scope)
        .put("source", r.source).put("status", r.status).put("version", r.version).put("created", r.created)
        .put("updated", r.updated).put("evidence", r.evidence).put("notes", r.notes).put("hash", hash(r.text))
        .put("agents", AGENTS)

    fun fromJson(o: JSONObject): Rule = Rule(o.optString("id"), o.optString("text"), o.optString("scope").ifBlank { SCOPE_ALL },
        o.optString("source"), o.optString("status").ifBlank { ST_DRAFT }.lowercase(Locale.ROOT), o.optInt("version", 1).coerceAtLeast(1),
        o.optString("created"), o.optString("updated"), o.optString("evidence"), o.optString("notes"))

    fun now(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Africa/Dar_es_Salaam") }.format(Date())

    // ---------------- settings (link / secret) ----------------

    // [IR_P009] Link and secret: Settings override, else the build (GitHub secrets) – the build value survives reinstall
    fun url(ctx: Context): String = (sp(ctx).getString("url", "") ?: "").trim().ifEmpty { BuildConfig.INSTRUCTION_URL.trim() }
    fun token(ctx: Context): String = (sp(ctx).getString("token", "") ?: "").trim().ifEmpty { BuildConfig.INSTRUCTION_TOKEN.trim() }
    fun setLink(ctx: Context, url: String, token: String) = sp(ctx).edit().putString("url", url.trim()).putString("token", token.trim()).apply()
    fun configured(ctx: Context): Boolean = url(ctx).startsWith("https://") && token(ctx).isNotEmpty()
    fun lastSync(ctx: Context): String = sp(ctx).getString("last_sync", "") ?: ""
    fun lastResult(ctx: Context): String = sp(ctx).getString("last_result", "never synced") ?: "never synced"
    fun pending(ctx: Context): Boolean = sp(ctx).getBoolean("dirty", false)
    private fun pendingEvidence(ctx: Context): JSONArray = try { JSONArray(sp(ctx).getString("evidence_q", "[]")) } catch (_: Exception) { JSONArray() }

    // ---------------- hooks used by the app ----------------

    // [IR_P010] First run: migrate the existing instructions (LRN-01.05). Safe to call every start.
    fun migrateIfNeeded(ctx: Context) {
        if (sp(ctx).getBoolean("migrated_a087", false)) return
        val prefs = Prefs(ctx)
        val stored = load(ctx)
        if (stored.isEmpty()) {
            val (rules, issued) = reconcile(emptyList(), prefs.systemPrompt, SRC_MIGRATED, now(), sp(ctx).getInt("issued", 0))
            save(ctx, rules, issued)
        }
        sp(ctx).edit().putBoolean("migrated_a087", true).apply()
    }

    // [IR_P011] Call right after the instructions were saved by one of the four channels
    fun afterSave(ctx: Context, source: String, evidenceJpegB64: String = "", note: String = "") {
        try {
            val prefs = Prefs(ctx)
            val before = load(ctx).map { it.id }.toSet()
            val (rules, issued) = reconcile(load(ctx), prefs.systemPrompt, source, now(), sp(ctx).getInt("issued", 0))
            save(ctx, rules, issued)
            if (evidenceJpegB64.isNotEmpty()) {
                // link the screenshot to the rule it created (or the matching existing rule)
                val added = rules.filter { it.id !in before }.map { it.id }
                val target = added.lastOrNull() ?: rules.lastOrNull { it.status == ST_APPROVED && norm(it.text) == norm(note) }?.id
                if (target != null) {
                    val q = pendingEvidence(ctx).put(JSONObject().put("id", target).put("image", evidenceJpegB64).put("note", note.take(300)))
                    while (q.length() > 5) q.remove(0)    // keep at most 5 queued screenshots on the phone
                    sp(ctx).edit().putString("evidence_q", q.toString()).apply()
                }
            }
            syncSoon(ctx)
        } catch (_: Exception) { }
    }

    // [IR_P011b] LRN-05.06: a supervisor recommendation sent to the sheet as a DRAFT (never active until approved)
    fun addDraft(ctx: Context, text: String, notes: String): String {
        val t = text.trim()
        if (t.isEmpty()) return ""
        val rules = load(ctx)
        rules.firstOrNull { norm(it.text) == norm(t) }?.let { return it.id }
        val id = nextId(rules, sp(ctx).getInt("issued", 0))
        save(ctx, rules + Rule(id, t, SCOPE_ALL, "supervisor", ST_DRAFT, 1, now(), now(), notes = notes.take(300)),
            id.removePrefix("INS-").toInt())
        syncSoon(ctx)
        return id
    }

    // ---------------- sync with the sheet (background thread only) ----------------

    // [IR_P012a] Signature of a rule as last synced (text + status + scope)
    fun sig(r: Rule): String = hash(r.text) + "|" + r.status + "|" + r.scope

    // [IR_P012c] Three-way merge per rule against the last synced snapshot (mirrored in the Python test):
    //            only on the phone → keep (it will be pushed); only in the sheet → take it; changed in the sheet
    //            since the last sync → the sheet wins (the owner's edit in the register is deliberate); otherwise keep
    //            the phone's version (a change made on the phone is pushed). Returns the merged list and the rules
    //            taken from the sheet (these are the only ones applied to the instructions).
    fun merge(local: List<Rule>, remote: List<Rule>, snap: Map<String, String>): Pair<List<Rule>, List<Rule>> {
        val l = local.associateBy { it.id }; val r = remote.associateBy { it.id }
        val out = mutableListOf<Rule>(); val fromSheet = mutableListOf<Rule>()
        (l.keys + r.keys).sortedBy { it }.forEach { id ->
            val a = l[id]; val b = r[id]
            when {
                b == null -> out.add(a!!)
                a == null -> { val n = b.copy(source = b.source.ifBlank { SRC_SHEET }); out.add(n); fromSheet.add(n) }
                sig(b) != snap[id] && sig(b) != sig(a) -> { out.add(b); fromSheet.add(b) }
                else -> out.add(a.copy(evidence = a.evidence.ifBlank { b.evidence }, version = maxOf(a.version, b.version)))
            }
        }
        return out to fromSheet
    }

    private fun snapshot(ctx: Context): Map<String, String> = try {
        val o = JSONObject(sp(ctx).getString("snap", "{}") ?: "{}"); o.keys().asSequence().associateWith { o.optString(it) }
    } catch (_: Exception) { emptyMap() }

    private fun saveAll(ctx: Context, rules: List<Rule>, snapToo: Boolean) = synchronized(lock) {
        val a = JSONArray(); rules.forEach { a.put(toJson(it)) }
        val issued = maxOf(sp(ctx).getInt("issued", 0), rules.mapNotNull { it.id.removePrefix("INS-").toIntOrNull() }.maxOrNull() ?: 0)
        val e = sp(ctx).edit().putString("rules", a.toString()).putInt("issued", issued)
        if (snapToo) { val o = JSONObject(); rules.forEach { o.put(it.id, sig(it)) }; e.putString("snap", o.toString()).putBoolean("dirty", false) }
        e.commit()
    }

    // [IR_P012] Pull the sheet, merge (owner edits in the sheet win), apply approved/retired rows to the instructions,
    //           push the result, upload queued screenshots. Background thread only.
    fun sync(ctx: Context): String {
        migrateIfNeeded(ctx)
        if (!configured(ctx)) return note(ctx, "not set up (no register link)")
        val prefs = Prefs(ctx)
        return try {
            // record any change of the instructions not seen yet (e.g. restored from a backup)
            val (rec, issued) = reconcile(load(ctx), prefs.systemPrompt, SRC_SETTINGS, now(), sp(ctx).getInt("issued", 0))
            save(ctx, rec, issued)
            val remote = pull(ctx)
            // reinstall restore: nothing on the phone but the migrated default instructions, and the sheet has rules
            val restoring = rec.all { it.source == SRC_MIGRATED } && prefs.systemPrompt.trim() == Prefs.DEFAULT_PROMPT.trim() &&
                remote.any { it.status == ST_APPROVED && forApp(it) }
            val local = if (restoring) emptyList() else rec
            val (merged, fromSheet) = merge(local, remote, if (restoring) emptyMap() else snapshot(ctx))
            val base = if (restoring) "" else prefs.systemPrompt
            val updated = applyRemote(base, local, fromSheet.filter { forApp(it) })
            var changed = false
            if (updated.isNotBlank() && updated != prefs.systemPrompt.trim()) changed = prefs.setSystemPromptNow(updated)
            saveAll(ctx, merged, false)
            val arr = JSONArray(); merged.forEach { arr.put(toJson(it)) }
            val pushed = JSONObject(call(ctx, body(ctx, "push").put("rules", arr)))
            if (!pushed.optBoolean("ok")) throw IllegalStateException("sheet said: " + pushed.optString("error", "no"))
            saveAll(ctx, merged, true)
            val q = pendingEvidence(ctx)
            for (i in 0 until q.length()) {
                val e = q.getJSONObject(i)
                val r = JSONObject(call(ctx, body(ctx, "evidence").put("id", e.optString("id")).put("image", e.optString("image")).put("note", e.optString("note"))))
                if (r.optBoolean("ok")) setEvidence(ctx, e.optString("id"), r.optString("url"))
            }
            sp(ctx).edit().putString("evidence_q", "[]").apply()
            val approved = merged.count { it.status == ST_APPROVED }
            note(ctx, (if (restoring) "restored from the sheet: " else "synced: ") + "$approved approved rule(s)" +
                (if (changed) ", instructions updated from the sheet" else ""))
        } catch (e: Exception) {
            note(ctx, "offline – will retry (" + AutoReplyLog.scrub(e.message ?: e.javaClass.simpleName) + ")")
        }
    }

    // [IR_P012b] Rules meant for this app (scope all or sinnogram)
    fun forApp(r: Rule): Boolean = r.scope == SCOPE_ALL || r.scope == "sinnogram"

    private fun pull(ctx: Context): List<Rule> {
        val res = JSONObject(call(ctx, body(ctx, "pull")))
        if (!res.optBoolean("ok")) throw IllegalStateException("sheet said: " + res.optString("error", "no"))
        val ra = res.optJSONArray("rules") ?: JSONArray()
        return (0 until ra.length()).map { fromJson(ra.getJSONObject(it)) }.filter { it.id.startsWith("INS-") }
    }

    private fun setEvidence(ctx: Context, id: String, url: String) {
        val rules = load(ctx).map { if (it.id == id) it.copy(evidence = url) else it }
        synchronized(lock) {
            val a = JSONArray(); rules.forEach { a.put(toJson(it)) }
            sp(ctx).edit().putString("rules", a.toString()).apply()
        }
    }

    private fun note(ctx: Context, s: String): String {
        sp(ctx).edit().putString("last_result", s).putString("last_sync", now()).apply()
        return s
    }

    private fun body(ctx: Context, action: String): JSONObject = JSONObject().put("action", action).put("token", token(ctx))
        .put("device", "SINNOGRAM " + android.os.Build.MODEL).put("version", BuildConfig.VERSION_NAME)

    // [IR_P014] One HTTP call; Apps Script answers a POST with a redirect that is followed with a GET
    internal fun call(ctx: Context, json: JSONObject?): String {
        var u = url(ctx)
        var post = json != null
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

    // ---------------- scheduling ----------------

    // [IR_P015] Every 30 minutes with internet (and LRN-05 supervision once a day)
    fun schedule(ctx: Context) {
        try {
            val req = PeriodicWorkRequest.Builder(InstructionSyncWorker::class.java, 30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
        } catch (_: Exception) { }
    }

    // [IR_P016] A quick sync on a background thread (after a save)
    fun syncSoon(ctx: Context) {
        val app = ctx.applicationContext
        Thread { try { sync(app) } catch (_: Exception) { } }.start()
    }
}

// [IR_P017] Background job: sync the register, then run the daily supervision when it is due
class InstructionSyncWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        InstructionRegister.sync(applicationContext)
        InstructionSupervisor.runIfDue(applicationContext)
        return Result.success()
    }
}
