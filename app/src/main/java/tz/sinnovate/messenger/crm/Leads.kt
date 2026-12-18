/*
 * File: crm/Leads.kt
 * Purpose: SIN-A01 (CRM – Leads list): the people who wrote in about a course or a tax problem, kept as leads with
 *          their problem in their own words, so they can be followed up.
 * What it does: SIN-A01.01 – decides whether a 1-to-1 customer message shows interest (English + Swahili topic words)
 *               and which topics it is about; creates or updates the lead (name, number, first words, last words,
 *               topics, dates). Group chats are never captured.
 *               SIN-A01.02 – lead status New → Contacted → Enrolled (or Lost), newest first.
 *               SIN-A01.03 – the task text that asks the AI for a short personal follow-up from the lead's own words.
 *               SIN-A01.04 – the weekly summary (new leads in the last 7 days and the most asked-about topics).
 *               The leads live in files/crm_leads.json, only on this phone (SIN-A01.05 copies them to a private
 *               Google Sheet, see LeadSync.kt). The pure rules are mirrored in tools/test_crm_leads_sin175.py.
 * Created: 2026-12-18 (SIN-A01, A089)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

object Leads {

    const val FILE = "crm_leads.json"
    const val NEW = "new"
    const val CONTACTED = "contacted"
    const val ENROLLED = "enrolled"
    const val LOST = "lost"
    const val WEEK_MS = 7L * 86_400_000L
    const val WORDS_MAX = 300
    const val KEEP_MAX = 500

    data class Lead(
        val key: String, val name: String, val number: String?, val pkg: String,
        val firstWords: String, val lastWords: String, val topics: List<String>,
        val status: String, val createdAt: Long, val updatedAt: Long, val lastMsgAt: Long,
        val contactedAt: Long, val synced: Boolean
    )

    // ---------- pure rules (mirrored in tools/test_crm_leads_sin175.py) ----------

    // [m_crm_Leads_P001] Topic name -> words that point to it (lower case; English and Swahili)
    val TOPICS: List<Pair<String, List<String>>> = listOf(
        "PAYE" to listOf("paye"),
        "IDRAS" to listOf("idras"),
        "VAT" to listOf("vat"),
        "Tax returns" to listOf("tax return", "returns", "ritani"),
        "Income tax" to listOf("income tax", "kodi ya mapato"),
        "Withholding tax" to listOf("withholding", "kodi ya zuio"),
        "Excel" to listOf("excel"),
        "Audit" to listOf("audit", "ukaguzi"),
        "Accounting" to listOf("accounting", "uhasibu", "financial statement"),
        "Fee" to listOf("fee", "price", "cost", "how much", "bei", "ada", "gharama"),
        "Registration" to listOf("register", "registration", "enrol", "enroll", "jiandikisha", "kujisajili", "usajili", "sajili"),
        "Course" to listOf("course", "class", "training", "kozi", "darasa", "mafunzo", "semina", "session"),
        "Payment" to listOf("payment", "pay ", "lipa", "malipo", "mpesa", "m-pesa")
    )

    // [m_crm_Leads_P002] Topics found in one message, in the order of TOPICS (a word must start at a word boundary)
    fun topicsOf(text: String): List<String> {
        val t = " " + text.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}\\-]+"), " ").trim() + " "
        return TOPICS.filter { (_, words) -> words.any { w -> t.contains(" " + w.trim() + (if (w.endsWith(" ")) " " else "")) } }
            .map { it.first }
    }

    // [m_crm_Leads_P003] A message is interest when it names at least one topic (a photo caption counts too)
    fun isInterest(text: String): Boolean = text.isNotBlank() && topicsOf(text).isNotEmpty()

    // [m_crm_Leads_P004] Merge a new interest message into a lead (or start one); topics keep their first-seen order
    fun merge(old: Lead?, key: String, name: String, number: String?, pkg: String, text: String, now: Long): Lead {
        val words = text.trim().replace(Regex("\\s+"), " ").take(WORDS_MAX)
        val found = topicsOf(text)
        if (old == null) return Lead(key, name, number, pkg, words, words, found, NEW, now, now, now, 0L, false)
        val topics = (old.topics + found).distinct()
        // A lost lead that writes again about a topic is back to New; Contacted / Enrolled keep their status
        val status = if (old.status == LOST) NEW else old.status
        return old.copy(name = name.ifBlank { old.name }, number = number ?: old.number, pkg = pkg.ifBlank { old.pkg },
            lastWords = words, topics = topics, status = status, updatedAt = now, lastMsgAt = now, synced = false)
    }

    // [m_crm_Leads_P005] Status order for the "next status" button: New → Contacted → Enrolled
    fun nextStatus(s: String): String = when (s) { NEW -> CONTACTED; CONTACTED -> ENROLLED; else -> NEW }

    // [m_crm_Leads_P006] Label shown on the row
    fun statusLabel(s: String): String = when (s) {
        NEW -> "🆕 New"; CONTACTED -> "📨 Contacted"; ENROLLED -> "🎓 Enrolled"; LOST -> "Lost"; else -> s }

    // [m_crm_Leads_P007] SIN-A01.04 – weekly summary line: new leads in the last 7 days and the top 3 topics
    fun weeklySummary(leads: List<Lead>, now: Long): String {
        val week = leads.filter { now - it.createdAt <= WEEK_MS }
        val counts = leads.filter { now - it.lastMsgAt <= WEEK_MS }.flatMap { it.topics }.groupingBy { it }.eachCount()
        val top = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(3).joinToString(", ") { "${it.key} (${it.value})" }
        val n = week.size
        val head = if (n == 1) "1 new lead this week" else "$n new leads this week"
        return if (top.isEmpty()) head else "$head · most asked: $top"
    }

    // [m_crm_Leads_P008] SIN-A01.03 – the task added to the normal system prompt for a follow-up draft
    fun followUpTask(name: String, firstWords: String, lastWords: String, topics: List<String>): String =
        "\n\nTASK: Write ONE short, warm WhatsApp follow-up message to $name, who contacted Sinnovate Institute earlier " +
            "and has not continued. Use their own words to show you remember what they needed. " +
            "What they first wrote: \"$firstWords\". " +
            (if (lastWords != firstWords) "What they last wrote: \"$lastWords\". " else "") +
            (if (topics.isNotEmpty()) "Topics: ${topics.joinToString(", ")}. " else "") +
            "Offer the most relevant course or next step with only facts from your knowledge (never invent fees or dates). " +
            "Reply in the language they used. No menu, no list of numbers, at most 3 sentences. Output only the message."

    // [m_crm_Leads_P009] Newest activity first; Lost at the end
    fun sorted(leads: List<Lead>): List<Lead> =
        leads.sortedWith(compareBy<Lead> { if (it.status == LOST) 1 else 0 }.thenByDescending { it.lastMsgAt })

    // ---------- storage (files/crm_leads.json, this phone only) ----------

    private val lock = Any()
    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, FILE)

    // [m_crm_Leads_P010] Read every lead (a broken file reads as empty, never crashes)
    fun all(ctx: Context): List<Lead> = synchronized(lock) {
        val o = try { JSONObject(file(ctx).takeIf { it.exists() }?.readText() ?: "{}") } catch (_: Exception) { JSONObject() }
        o.keys().asSequence().mapNotNull { k -> o.optJSONObject(k)?.let { fromJson(it) } }.toList()
    }

    // [m_crm_Leads_P011] Write all leads (atomic: temp file then rename); keeps the newest KEEP_MAX
    private fun saveAll(ctx: Context, leads: List<Lead>) {
        val o = JSONObject()
        leads.sortedByDescending { it.updatedAt }.take(KEEP_MAX).forEach { o.put(it.key, toJson(it)) }
        val f = file(ctx)
        val tmp = File(f.parentFile, "$FILE.tmp")
        tmp.writeText(o.toString())
        if (!tmp.renameTo(f)) { f.writeText(o.toString()); tmp.delete() }
    }

    // [m_crm_Leads_P012] SIN-A01.01 – called for every incoming 1-to-1 customer message; returns true when a lead changed
    fun noteIncoming(ctx: Context, key: String, name: String, number: String?, pkg: String, group: Boolean,
                     text: String, now: Long = System.currentTimeMillis()): Boolean {
        if (group || !LeadSync.capture(ctx)) return false
        val existing = get(ctx, key)
        // A known lead keeps its last words fresh even when the new message names no topic
        if (!isInterest(text) && existing == null) return false
        if (!isInterest(text) && existing != null) {
            val words = text.trim().replace(Regex("\\s+"), " ").take(WORDS_MAX)
            if (words.isEmpty()) return false
            update(ctx, existing.copy(lastWords = words, lastMsgAt = now, updatedAt = now, synced = false))
            return true
        }
        update(ctx, merge(existing, key, name, number, pkg, text, now))
        return true
    }

    fun get(ctx: Context, key: String): Lead? = all(ctx).firstOrNull { it.key == key }

    // [m_crm_Leads_P013] Replace one lead
    fun update(ctx: Context, lead: Lead) = synchronized(lock) {
        saveAll(ctx, all(ctx).filter { it.key != lead.key } + lead)
    }

    // [m_crm_Leads_P014] Change the status (Contacted also records when)
    fun setStatus(ctx: Context, key: String, status: String, now: Long = System.currentTimeMillis()) {
        val l = get(ctx, key) ?: return
        update(ctx, l.copy(status = status, updatedAt = now, synced = false,
            contactedAt = if (status == CONTACTED) now else l.contactedAt))
    }

    // [m_crm_Leads_P015] Remove one lead from the list (the chat itself is not touched)
    fun remove(ctx: Context, key: String) = synchronized(lock) { saveAll(ctx, all(ctx).filter { it.key != key }) }

    // [m_crm_Leads_P016] Mark leads as copied to the Sheet
    fun markSynced(ctx: Context, keys: Set<String>) = synchronized(lock) {
        saveAll(ctx, all(ctx).map { if (it.key in keys) it.copy(synced = true) else it })
    }

    fun toJson(l: Lead): JSONObject = JSONObject().put("key", l.key).put("name", l.name).put("number", l.number ?: "")
        .put("pkg", l.pkg).put("first", l.firstWords).put("last", l.lastWords).put("topics", JSONArray(l.topics))
        .put("status", l.status).put("created", l.createdAt).put("updated", l.updatedAt).put("lastMsg", l.lastMsgAt)
        .put("contacted", l.contactedAt).put("synced", l.synced)

    fun fromJson(o: JSONObject): Lead? {
        val key = o.optString("key").ifBlank { return null }
        val t = o.optJSONArray("topics") ?: JSONArray()
        return Lead(key, o.optString("name"), o.optString("number").ifBlank { null }, o.optString("pkg"),
            o.optString("first"), o.optString("last"), (0 until t.length()).map { t.optString(it) }.filter { it.isNotBlank() },
            o.optString("status").ifBlank { NEW }, o.optLong("created"), o.optLong("updated"), o.optLong("lastMsg"),
            o.optLong("contacted"), o.optBoolean("synced", false))
    }
}
