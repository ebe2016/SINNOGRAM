/*
 * File: SnippePay.kt
 * Purpose: Mobile-money payment inside the WhatsApp chat for the customer buttons (A084, INT-04): the customer
 *          picks a course, confirms, and their phone shows the M-Pesa / Airtel Money / Mixx by Yas / HaloPesa PIN
 *          prompt from Snippe. No website visit is needed.
 * What it does:
 *   - start(): in the background, asks Snippe (POST /v1/payments, payment_type "mobile") to send the PIN prompt to
 *     the paying number for the course fee from the live svt.ac.tz course record (discount price first), and saves
 *     the payment in files/customer_private/snippe_payments.json (left out of backups).
 *   - The poll worker (SnippePollWorker) asks Snippe for the status every 20 s for up to 10 minutes. When the
 *     payment completes, the customer gets a receipt in the same chat, the registration is marked paid, the chat
 *     goes on the Officer list ("send the joining link") and you get a notification. A failed or expired payment
 *     gets a short "not completed – reply PAY to try again" message. The AI never sends or promises the class link itself.
 *   - The Snippe API key is typed in Customer buttons → Mobile-money payments and is kept in the secure settings
 *     file (key_snippe), never in backups or logs. Off by default: with it off, How to pay works as before (link).
 *   - The PIN is only ever entered on the customer's phone prompt; SINNOGRAM never asks for it.
 * Created: 2026-12-16 (A084)
 */
package tz.sinnovate.messenger

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.Data
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object SnippePay {

    const val API = "https://api.snippe.sh/v1"
    private const val FILE = "snippe_payments.json"
    const val POLL_SECONDS = 20L
    const val POLL_FOR_MS = 10 * 60_000L
    private const val CHANNEL = "snippe_payments"
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())

    // [P001] Ready = switched on and a key that looks like a Snippe key
    fun ready(prefs: Prefs): Boolean = prefs.snpOn && keyLooksValid(prefs.snpKey)

    fun keyLooksValid(k: String): Boolean = Regex("^snp_[A-Za-z0-9_\\-]{16,}$").matches(k.trim())

    // [P002] Tanzanian mobile number in 2557XXXXXXXX / 2556XXXXXXXX form, or null
    fun tzMobile(raw: String): String? {
        val d = raw.filter { it.isDigit() }
        val m = Regex("^(?:255|0)?([67]\\d{8})$").find(d) ?: return null
        return "255" + m.groupValues[1]
    }

    fun local(p: String): String = if (p.startsWith("255") && p.length == 12) "0" + p.substring(3) else p

    fun money(amount: Long): String = "TSh " + String.format(java.util.Locale.US, "%,d", amount)

    // [P003] Fee in shillings from the live course record (discount price first; prices are stored in cents)
    fun feeFor(prefs: Prefs, courseId: String): Long? = try {
        val arr = org.json.JSONArray(prefs.knowCoursesJson.ifBlank { "[]" })
        var out: Long? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") != courseId) continue
            val cur = o.optString("currency", "TZS").ifBlank { "TZS" }
            if (!cur.equals("TZS", true)) break
            val disc = if (o.isNull("discount_price_cents")) 0L else o.optLong("discount_price_cents")
            val price = if (o.isNull("price_cents")) 0L else o.optLong("price_cents")
            val cents = if (disc in 1 until price) disc else price
            if (cents > 0) out = cents / 100
        }
        out
    } catch (_: Exception) { null }

    // [P004] Split a full name for Snippe (first word, last word)
    fun splitName(name: String): Pair<String, String> {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "Customer" to "Customer"
        return parts.first() to (if (parts.size > 1) parts.last() else parts.first())
    }

    data class Payment(val ref: String, val chatKey: String, val chatName: String, val course: String,
                       val amount: Long, val phone: String, val name: String, val email: String,
                       val status: String, val created: Long, val reason: String = "")

    private fun file(ctx: Context) = File(File(ctx.applicationContext.filesDir, CustomerFlow.PRIVATE_DIR).apply { mkdirs() }, FILE)
    private fun loadAll(ctx: Context): JSONObject =
        file(ctx).let { if (it.exists()) runCatching { JSONObject(it.readText()) }.getOrElse { JSONObject() } else JSONObject() }

    fun save(ctx: Context, p: Payment) = synchronized(lock) {
        val all = loadAll(ctx)
        all.put(p.ref, JSONObject().put("ref", p.ref).put("chatKey", p.chatKey).put("chatName", p.chatName)
            .put("course", p.course).put("amount", p.amount).put("phone", p.phone).put("name", p.name)
            .put("email", p.email).put("status", p.status).put("created", p.created).put("reason", p.reason))
        file(ctx).writeText(all.toString())
    }

    fun get(ctx: Context, ref: String): Payment? = synchronized(lock) {
        loadAll(ctx).optJSONObject(ref)?.let { o ->
            Payment(o.optString("ref"), o.optString("chatKey"), o.optString("chatName"), o.optString("course"),
                o.optLong("amount"), o.optString("phone"), o.optString("name"), o.optString("email"),
                o.optString("status"), o.optLong("created"), o.optString("reason"))
        }
    }

    fun all(ctx: Context): List<Payment> = synchronized(lock) {
        val a = loadAll(ctx); val out = mutableListOf<Payment>()
        a.keys().forEach { k -> get(ctx, k)?.let { out.add(it) } }
        out.sortedByDescending { it.created }
    }

    // [P005] The open (pending) payment for a chat started in the last 10 minutes, if any
    fun openFor(ctx: Context, chatKey: String, now: Long = System.currentTimeMillis()): Payment? =
        all(ctx).firstOrNull { it.chatKey == chatKey && it.status == "pending" && now - it.created < POLL_FOR_MS }

    // [P006] Same chat + course + number within 10 minutes gives the same key, so a double tap never charges twice
    fun idempotencyKey(chatKey: String, course: String, phone: String, now: Long): String {
        val h = MessageDigest.getInstance("SHA-1").digest("$chatKey|$course|$phone|${now / 600_000L}".toByteArray())
        return "sg" + h.joinToString("") { "%02x".format(it) }.take(26)
    }

    // [P007] One HTTPS call to Snippe; returns (code, JSON body or empty)
    private fun call(key: String, method: String, path: String, body: JSONObject?, idem: String?): Pair<Int, JSONObject> {
        val c = URL(API + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15000; c.readTimeout = 30000
            c.setRequestProperty("Authorization", "Bearer $key")
            c.setRequestProperty("Accept", "application/json")
            if (idem != null) c.setRequestProperty("Idempotency-Key", idem)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return code to (runCatching { JSONObject(txt) }.getOrElse { JSONObject() })
        } finally { c.disconnect() }
    }

    fun requestBody(amount: Long, phone: String, name: String, email: String, course: String, chatKey: String): JSONObject {
        val (first, last) = splitName(name)
        return JSONObject()
            .put("payment_type", "mobile")
            .put("details", JSONObject().put("amount", amount).put("currency", "TZS"))
            .put("phone_number", phone)
            .put("customer", JSONObject().put("firstname", first).put("lastname", last).put("email", email))
            .put("metadata", JSONObject().put("source", "sinnogram").put("course", course.take(120)).put("chat", chatKey.take(60)))
    }

    // [P008] Start a payment (call from the main thread: the network work runs on a background thread)
    fun start(ctx: Context, chatKey: String, chatName: String, course: String, amount: Long, phone: String,
              name: String, email: String) {
        val app = ctx.applicationContext
        Thread {
            val prefs = Prefs(app)
            val now = System.currentTimeMillis()
            val msg: String = try {
                val (code, res) = call(prefs.snpKey.trim(), "POST", "/payments",
                    requestBody(amount, phone, name, email, course, chatKey), idempotencyKey(chatKey, course, phone, now))
                val ref = res.optJSONObject("data")?.optString("reference").orEmpty()
                if (code in 200..299 && ref.isNotBlank()) {
                    save(app, Payment(ref, chatKey, chatName, course, amount, phone, name, email, "pending", now))
                    schedulePoll(app, ref)
                    AutoReplyLog.record(app, chatName, "INFO", "Payment prompt sent: ${money(amount)} for $course to ${local(phone)} (ref $ref)")
                    ""
                } else {
                    AutoReplyLog.record(app, chatName, "ERR", "Snippe refused the payment request (HTTP $code): " +
                        AutoReplyLog.scrub(res.optString("message").take(160)))
                    "Sorry, the payment prompt could not be sent right now. Reply PAY to try again, or OFFICER to talk to an officer."
                }
            } catch (e: Exception) {
                AutoReplyLog.record(app, chatName, "ERR", "Snippe not reachable: " + AutoReplyLog.scrub(e.message ?: "error"))
                "Sorry, the payment prompt could not be sent right now. Reply PAY to try again, or OFFICER to talk to an officer."
            }
            if (msg.isNotEmpty()) main.post { tell(app, chatKey, chatName, msg) }
        }.start()
    }

    // [P009] Ask Snippe for the status of one payment; null when unknown / unreachable
    fun fetchStatus(ctx: Context, ref: String): Pair<String, String>? = try {
        val (code, res) = call(Prefs(ctx).snpKey.trim(), "GET", "/payments/" + java.net.URLEncoder.encode(ref, "UTF-8"), null, null)
        val d = res.optJSONObject("data")
        if (code in 200..299 && d != null) d.optString("status") to d.optString("failure_reason") else null
    } catch (_: Exception) { null }

    fun schedulePoll(ctx: Context, ref: String) {
        WorkManager.getInstance(ctx).enqueueUniqueWork("snippe_poll_$ref", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SnippePollWorker>().setInitialDelay(POLL_SECONDS, TimeUnit.SECONDS)
                .setInputData(Data.Builder().putString("ref", ref).build()).build())
    }

    // [P010] Decide what a status means: "paid", "failed", "wait" or "give_up"
    fun verdict(status: String, createdAt: Long, now: Long): String = when (status.lowercase()) {
        "completed", "success", "successful", "paid" -> "paid"
        "failed", "expired", "voided", "cancelled", "canceled", "reversed" -> "failed"
        else -> if (now - createdAt > POLL_FOR_MS) "give_up" else "wait"
    }

    fun receiptText(p: Payment): String =
        "✅ Payment received – thank you, ${p.name}!\nAmount: ${money(p.amount)}\nCourse: ${p.course}\nReference: ${p.ref}\n\n" +
        "An officer will send your joining instructions (including the class link) here and by email before the first day.\n" +
        "Malipo yamepokelewa – asante! Afisa atakutumia maelekezo ya kujiunga kabla ya siku ya kwanza."

    fun failedText(p: Payment, reason: String): String =
        "The payment of ${money(p.amount)} was not completed" + (if (reason.isNotBlank()) " ($reason)" else "") +
        ". No money was taken. Reply PAY to try again, or OFFICER to talk to an officer.\n" +
        "Malipo hayakukamilika. Jibu LIPA kujaribu tena."

    // [P011] One poll step (from the worker); returns true when it should poll again
    fun pollOnce(ctx: Context, ref: String): Boolean {
        val p = get(ctx, ref) ?: return false
        if (p.status != "pending") return false
        val now = System.currentTimeMillis()
        val st = fetchStatus(ctx, ref)
        return when (verdict(st?.first ?: "", p.created, now)) {
            "paid" -> {
                val done = p.copy(status = "completed")
                save(ctx, done)
                CustomerFlow.markPaid(ctx, p.chatKey, p.ref, p.amount, p.course)
                main.post {
                    tell(ctx, p.chatKey, p.chatName, receiptText(done))
                    WaListenerService.instance?.noteOfficerFromFlow(p.chatKey, p.chatName,
                        "PAID ${money(p.amount)} – ${p.course}: send joining instructions")
                }
                notifyOwner(ctx, "Paid: ${money(p.amount)} – ${p.chatName}", "${p.course}. Ref ${p.ref}. Send the joining instructions.")
                AutoReplyLog.record(ctx, p.chatName, "SENT", "Payment completed: ${money(p.amount)} for ${p.course} (ref ${p.ref})")
                false
            }
            "failed" -> {
                save(ctx, p.copy(status = "failed", reason = st?.second.orEmpty()))
                main.post { tell(ctx, p.chatKey, p.chatName, failedText(p, st?.second.orEmpty())) }
                AutoReplyLog.record(ctx, p.chatName, "INFO", "Payment not completed (${st?.first}) ref ${p.ref}")
                false
            }
            "give_up" -> {
                save(ctx, p.copy(status = "unconfirmed"))
                notifyOwner(ctx, "Payment not confirmed – ${p.chatName}", "${money(p.amount)} for ${p.course}, ref ${p.ref}. Check the Snippe dashboard.")
                false
            }
            else -> true
        }
    }

    // [P012] Write in the customer's chat: through the notification Reply button when there is one,
    // else the chat goes on the Officer list with the text to send (never lost)
    private fun tell(ctx: Context, chatKey: String, chatName: String, text: String) {
        val ok = WaListenerService.instance?.pushToChat(chatKey, chatName, text) == true
        if (!ok) {
            WaListenerService.instance?.noteOfficerFromFlow(chatKey, chatName, "Send this payment message: $text")
            notifyOwner(ctx, "Payment message for $chatName", text.take(200))
        }
    }

    private fun notifyOwner(ctx: Context, title: String, text: String) {
        try {
            if (!NotifyPrompt.canPost(ctx)) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "Customer payments", NotificationManager.IMPORTANCE_HIGH))
            }
            val open = PendingIntent.getActivity(ctx, 7840, Intent(ctx, CustomerButtonsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            nm.notify((title + text).hashCode(), NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(title).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build())
        } catch (_: Exception) { }
    }
}

// Polls Snippe for one payment every 20 s (re-schedules itself) until it is paid, failed or 10 minutes have passed
class SnippePollWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ref = inputData.getString("ref") ?: return Result.success()
        try {
            if (SnippePay.pollOnce(applicationContext, ref)) SnippePay.schedulePoll(applicationContext, ref)
        } catch (_: Exception) { SnippePay.schedulePoll(applicationContext, ref) }
        return Result.success()
    }
}
