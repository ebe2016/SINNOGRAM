/*
 * File: GroupFeatures.kt
 * Purpose: The rules of the two separate group features (SIN-A11 Group knowledge, SIN-A10 Group replies) – pure logic.
 * What it does: Keeps the ticked groups (read and back up), the choice for each group (Off, Ask me, By itself), the
 *               learned questions and answers with their state (new, used, left out), takes phone numbers, e-mail
 *               addresses and names out, gives the AI only what Ismail approved with Use it, and knows WhatsApp's words
 *               for a muted chat. No Android calls. Checked by tools/test_group_features_b06.py.
 * Created: 2026-12-26 (B06)
 */
package tz.sinnovate.messenger

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

object GroupFeatures {
    const val OFF = "off"
    const val ASK = "ask"
    const val AUTO = "auto"
    val MODES = listOf(OFF to "Off", ASK to "Ask me", AUTO to "By itself")

    const val NEW = "new"
    const val USED = "used"
    const val LEFT = "left"

    data class Pick(val key: String, val name: String)
    data class Learned(val id: String, val question: String, val answer: String, val group: String,
                       val asked: Int, val state: String, val time: Long)

    // "Tax Group (3 messages)" and "Tax Group" are the same group
    private val COUNT_RX = Regex("""\s*\(\d+\s+(?:new\s+)?messages?\)\s*:?.*$""", RegexOption.IGNORE_CASE)
    fun cleanName(name: String): String = name.replace(COUNT_RX, "").trim()
    fun nameKey(name: String): String = cleanName(name).lowercase().replace(Regex("\\s+"), " ")

    // ---- the groups to read ----
    fun parsePicks(json: String): List<Pick> = try {
        val a = JSONArray(json)
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Pick(o.optString("k"), o.optString("n")) } }
    } catch (_: Exception) { emptyList() }
    fun picksJson(l: List<Pick>): String = JSONArray().apply { l.forEach { put(JSONObject().put("k", it.key).put("n", it.name)) } }.toString()
    fun picked(l: List<Pick>, key: String, name: String): Boolean {
        val n = nameKey(name)
        return l.any { (it.key.isNotBlank() && it.key == key) || (n.isNotEmpty() && nameKey(it.name) == n) }
    }
    fun pick(l: List<Pick>, key: String, name: String, on: Boolean): List<Pick> {
        val rest = l.filter { !(it.key.isNotBlank() && it.key == key) && nameKey(it.name) != nameKey(name) }
        return if (on) rest + Pick(key, cleanName(name)) else rest
    }

    // ---- what it may do in each group ----
    fun parseModes(json: String): Map<String, String> = try {
        val o = JSONObject(json)
        o.keys().asSequence().associateWith { o.optString(it) }.filterValues { v -> MODES.any { it.first == v } }
    } catch (_: Exception) { emptyMap() }
    fun modesJson(m: Map<String, String>): String = JSONObject(m).toString()

    fun parseTimes(json: String): Map<String, Long> = try {
        val o = JSONObject(json)
        o.keys().asSequence().associateWith { o.optLong(it) }
    } catch (_: Exception) { emptyMap() }
    fun timesJson(m: Map<String, Long>): String = JSONObject(m).toString()

    // ---- one stable id for a message, so reading it twice (or from an exported chat) keeps it once ----
    fun messageId(group: String, sender: String, text: String, time: Long): String {
        val raw = nameKey(group) + "|" + time / 60_000L + "|" + sender.trim().lowercase() + "|" + text.trim()
        return "g" + MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).take(16).joinToString("") { "%02x".format(it) }
    }

    // ---- taking private details out ----
    private val NUMBER_RX = Regex("""\+?\d[\d\s\-()]{7,}\d""")
    private val MAIL_RX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    fun hidePrivate(text: String, names: Collection<String> = emptyList()): String {
        var t = MAIL_RX.replace(text, "[e-mail]")
        t = NUMBER_RX.replace(t) { m -> if (m.value.count { it.isDigit() } >= 9) "[number]" else m.value }
        names.map { it.trim().trimStart('~').trim() }.filter { it.length >= 3 && it != "You" }.sortedByDescending { it.length }.forEach { n ->
            t = t.replace(Regex("(?<![\\p{L}\\d])" + Regex.escape(n) + "(?![\\p{L}\\d])", RegexOption.IGNORE_CASE), "a member")
        }
        return t
    }

    // ---- what was learned ----
    fun parseLearned(json: String): List<Learned> = try {
        val a = JSONArray(json)
        (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Learned(o.optString("id"), o.optString("q"), o.optString("a"), o.optString("g"), o.optInt("c", 1), o.optString("s", NEW), o.optLong("t")) } }
    } catch (_: Exception) { emptyList() }
    fun learnedJson(l: List<Learned>): String = JSONArray().apply {
        l.forEach { put(JSONObject().put("id", it.id).put("q", it.question).put("a", it.answer).put("g", it.group).put("c", it.asked).put("s", it.state).put("t", it.time)) }
    }.toString()

    private fun qKey(q: String) = q.lowercase().replace(Regex("[^\\p{L}\\d]+"), " ").trim()

    // The AI's answer: {"items":[{"q":"…","a":"…","asked":2}]}. Anything else gives an empty list.
    fun parseFound(json: String, names: Collection<String>): List<Triple<String, String, Int>> = try {
        val a = JSONObject(json).optJSONArray("items") ?: JSONArray()
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            val q = hidePrivate(o.optString("q").trim(), names).take(300)
            val w = hidePrivate(o.optString("a").trim(), names).take(900)
            if (q.length < 6 || w.length < 2) null else Triple(q, w, o.optInt("asked", 1).coerceIn(1, 999))
        }
    } catch (_: Exception) { emptyList() }

    // A question already known only counts up. Its answer and its state never change by themselves.
    fun merge(old: List<Learned>, found: List<Triple<String, String, Int>>, group: String, now: Long, max: Int = 400): List<Learned> {
        val out = old.toMutableList()
        found.forEach { (q, a, n) ->
            val i = out.indexOfFirst { qKey(it.question) == qKey(q) }
            if (i >= 0) out[i] = out[i].copy(asked = out[i].asked + n)
            else out.add(Learned("k" + now + "_" + out.size, q, a, group, n, NEW, now))
        }
        if (out.size <= max) return out
        // too many: the oldest ones left out go first, then the oldest new ones; used ones always stay
        val spare = (out.filter { it.state == LEFT }.sortedBy { it.time } + out.filter { it.state == NEW }.sortedBy { it.time }).take(out.size - max).map { it.id }.toSet()
        return out.filter { it.id !in spare }
    }
    fun setState(l: List<Learned>, id: String, state: String): List<Learned> = l.map { if (it.id == id) it.copy(state = state) else it }

    // Only approved things reach the customer replies
    fun forAi(l: List<Learned>, max: Int = 8_000): String {
        val used = l.filter { it.state == USED }.sortedByDescending { it.time }
        if (used.isEmpty()) return ""
        val sb = StringBuilder("\n===== ANSWERS APPROVED BY SINNOVATE (learned from its groups; if the website text above says something else, follow the website) =====\n")
        for (x in used) {
            val line = "Q: ${x.question}\nA: ${x.answer}\n"
            if (sb.length + line.length > max) break
            sb.append(line)
        }
        return sb.toString()
    }

    // ---- WhatsApp's own signs for a muted chat ----
    private val MUTE_WORDS = setOf("muted", "mute", "muted chat", "chat muted", "notifications muted", "muted notifications")
    private val UNMUTE_WORDS = setOf("unmute", "unmute notifications", "unmute notification", "unmute chat", "unmute chats")
    fun isMuteSign(id: String, said: String): Boolean = (id.contains("mute") && !id.contains("unmute")) || said in MUTE_WORDS
    fun isUnmuteButton(said: String): Boolean = said in UNMUTE_WORDS
    fun isHeldSign(id: String, said: String): Boolean = id.contains("action_mode") || said in UNMUTE_WORDS ||
        said in setOf("mute notifications", "delete chat", "delete chats", "archive chat", "archive chats", "pin chat", "unpin chat", "pin chats")
}
