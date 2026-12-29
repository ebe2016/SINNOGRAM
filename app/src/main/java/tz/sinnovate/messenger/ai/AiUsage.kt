/*
 * File: AiUsage.kt
 * Purpose: SIN-A25 (B17) – the state of each AI key and what SINNOGRAM used, in plain words (asked by Ismail, 29 Dec 2026, 19:00).
 * What it does: Every call to an AI is counted on this phone: calls and failures for each day (30 days kept) and the last use. The last
 *               answer of the provider gives the state: Connected, Key refused or expired, Out of credit, Too many requests, Not
 *               answering, Could not check. A new key starts as "Not tested yet". Only counts, a time, a short code and a fingerprint of
 *               the key are kept; never the key, a message or an answer. The rules (kindOf, words, sums) have no Android calls and are
 *               mirrored in tools/test_ai_keys_b17.py. The bill itself stands with the provider: usageUrl opens its page.
 * Created: 2026-12-29 (B17)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AiUsage {

    enum class State { NONE, UNTESTED, OK, KEY, CREDIT, LIMIT, SERVER, NETWORK, OTHER }
    data class Sum(val today: Int, val month: Int, val failed: Int, val last: Long, val since: String)

    private const val FILE = "sinno_ai_usage"
    const val KEEP_DAYS = 30
    @Volatile private var app: Context? = null
    fun init(ctx: Context) { app = ctx.applicationContext }

    // ---------------- pure ----------------

    // What the provider's refusal means. Out of credit comes with different numbers, so its words are read first.
    fun kindOf(provider: String, message: String?): State {
        val m = (message ?: "").lowercase()
        val credit = m.contains("credit balance") || m.contains("insufficient_quota") || m.startsWith("http 402") ||
            (provider == "openai" && m.contains("exceeded your current quota"))
        if (credit) return State.CREDIT
        return when (AiAlerts.classify(message).first) {
            AiAlerts.Kind.KEY -> State.KEY
            AiAlerts.Kind.QUOTA -> State.LIMIT
            AiAlerts.Kind.SERVER -> State.SERVER
            AiAlerts.Kind.NETWORK -> State.NETWORK
            AiAlerts.Kind.OTHER -> State.OTHER
        }
    }

    fun words(s: State): String = when (s) {
        State.NONE -> "Disconnected: no key is saved"
        State.UNTESTED -> "Key saved, not tested yet"
        State.OK -> "Connected: it works"
        State.KEY -> "Key refused or expired"
        State.CREDIT -> "Out of credit: add money at the provider"
        State.LIMIT -> "Too many requests now, or the free limit is used up"
        State.SERVER -> "The provider is not answering now"
        State.NETWORK -> "Could not check: no internet"
        State.OTHER -> "It answered with a problem. Check the model name"
    }

    // ---------------- keeping ----------------

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private fun day(t: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(t))
    private fun fp(key: String?) = (key ?: "").trim().hashCode()
    private fun json(s: String?) = try { JSONObject(s ?: "{}") } catch (_: Exception) { JSONObject() }

    @Synchronized
    private fun count(p: String, failed: Boolean) {
        val ctx = app ?: return
        val now = System.currentTimeMillis()
        val days = json(sp(ctx).getString("days_$p", null))
        val d = days.optJSONArray(day(now)) ?: JSONArray().put(0).put(0)
        days.put(day(now), JSONArray().put(d.optInt(0) + 1).put(d.optInt(1) + if (failed) 1 else 0))
        val oldest = day(now - (KEEP_DAYS - 1) * 86_400_000L)
        days.keys().asSequence().toList().filter { it < oldest }.forEach { days.remove(it) }
        val e = sp(ctx).edit().putString("days_$p", days.toString()).putLong("last_$p", now)
        if (!sp(ctx).contains("since_$p")) e.putString("since_$p", day(now))
        e.apply()
    }

    // what the provider said about this key, and when
    fun saw(p: String, key: String?, s: State) {
        val ctx = app ?: return
        sp(ctx).edit().putString("state_$p", JSONObject().put("s", s.name).put("at", System.currentTimeMillis()).put("fp", fp(key)).toString()).apply()
    }

    fun ok(p: String, key: String?) { try { count(p, false); saw(p, key, State.OK) } catch (_: Exception) { } }
    fun failed(p: String, key: String?, e: Throwable) {
        if (key.isNullOrBlank()) return      // nothing was asked
        try {
            val net = e is java.net.SocketTimeoutException || e is java.net.UnknownHostException || e is java.net.ConnectException ||
                e is java.net.SocketException || e is javax.net.ssl.SSLException
            count(p, true)
            saw(p, key, if (net) State.NETWORK else kindOf(p, e.message))
        } catch (_: Exception) { }
    }

    // Pictures are made outside AiClient: the same counting around their calls
    fun <T> counted(p: String, key: String, go: () -> T): T =
        try { go().also { ok(p, key) } } catch (e: Exception) { failed(p, key, e); throw e }

    fun forget(ctx: Context, p: String) { sp(ctx).edit().remove("state_$p").apply() }

    // ---------------- reading ----------------

    // the state of the key that is saved now, and the time of the last check (0 = not known)
    fun state(ctx: Context, prefs: Prefs, p: String): Pair<State, Long> {
        val key = prefs.apiKey(p)
        if (key.isBlank()) return State.NONE to 0L
        val o = json(sp(ctx).getString("state_$p", null))
        if (o.has("s") && o.optInt("fp") == fp(key))
            return (try { State.valueOf(o.optString("s")) } catch (_: Exception) { State.OTHER }) to o.optLong("at")
        return (if (SetupScan.keyRejected(ctx, p, key)) State.KEY else if (prefs.keyVerified(p)) State.OK else State.UNTESTED) to 0L
    }

    fun sum(ctx: Context, p: String): Sum {
        val days = json(sp(ctx).getString("days_$p", null))
        val oldest = day(System.currentTimeMillis() - (KEEP_DAYS - 1) * 86_400_000L)
        var all = 0; var bad = 0
        days.keys().forEach { k -> if (k >= oldest) days.optJSONArray(k)?.let { all += it.optInt(0); bad += it.optInt(1) } }
        return Sum(days.optJSONArray(day(System.currentTimeMillis()))?.optInt(0) ?: 0, all, bad, sp(ctx).getLong("last_$p", 0L), sp(ctx).getString("since_$p", "") ?: "")
    }

    fun usageUrl(p: String): String = when (p) {
        "openai" -> "https://platform.openai.com/usage"
        "claude" -> "https://console.anthropic.com/settings/usage"
        else -> "https://aistudio.google.com/usage"
    }
}
