/*
 * File: MessageBox.kt
 * Purpose: SIN-A30 (B19) – the messages that came by a link and wait until you press Send.
 * What it does: Keeps up to MessageLinkRules.MAX_WAITING messages in a private file that is not backed up, so that a message is not lost
 *               when the phone is locked, accessibility is off or the app is closed. A message leaves the list only when WhatsApp took it
 *               or when you delete it. "Trying" is written down before WhatsApp opens: if the app stops in the middle, the message comes
 *               back as "not certain", never as sent. Of a sent message only a fingerprint and the time stay, to warn about a second one.
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

object MessageBox {

    const val WAITING = ""
    const val TRYING = "trying"
    const val UNSURE = "unsure"
    private const val KEEP_SENT = 30

    data class Item(val id: String, val number: String, val text: String, val at: Long, val state: String, val note: String)

    private fun file(ctx: Context) = File(ctx.applicationContext.noBackupFilesDir, "messages_from_links.json")

    private fun read(ctx: Context): JSONObject =
        try { JSONObject(file(ctx).readText()) } catch (_: Exception) { JSONObject() }

    // Written beside the old file and then put in its place: a stop in the middle leaves the old list whole
    private fun write(ctx: Context, o: JSONObject): Boolean = try {
        val f = file(ctx); val t = File(f.path + ".new")
        t.writeText(o.toString())
        t.renameTo(f)
    } catch (_: Exception) { false }

    // [P001] The list, oldest first
    @Synchronized
    fun list(ctx: Context): List<Item> {
        val a = read(ctx).optJSONArray("wait") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { o ->
            val st = o.optString("state")
            // the app stopped in the middle of a try: nobody knows whether it went
            val lost = st == TRYING && !MessageSender.running
            Item(o.optString("id"), o.optString("number"), o.optString("text"), o.optLong("at"), if (lost) UNSURE else st,
                if (lost) "SINNOGRAM was stopped while it was sending." else o.optString("note"))
        }
    }

    private fun save(ctx: Context, l: List<Item>, sent: JSONArray? = null): Boolean {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("number", it.number).put("text", it.text).put("at", it.at).put("state", it.state).put("note", it.note)) }
        return write(ctx, read(ctx).put("wait", a).also { if (sent != null) it.put("sent", sent) })
    }

    // [P002] A new one from a link: its id, or null when the list is full or could not be written. The same words to the same number stand once
    @Synchronized
    fun add(ctx: Context, number: String, text: String, now: Long = System.currentTimeMillis()): String? {
        val l = list(ctx)
        l.firstOrNull { it.number == number && it.text == text }?.let { return it.id }
        if (l.size >= MessageLinkRules.MAX_WAITING) return null
        val id = java.util.UUID.randomUUID().toString()
        return if (save(ctx, l + Item(id, number, text, now, WAITING, ""))) id else null
    }

    @Synchronized
    fun mark(ctx: Context, id: String, state: String, note: String): Boolean =
        save(ctx, list(ctx).map { if (it.id == id) it.copy(state = state, note = note) else it })

    @Synchronized
    fun delete(ctx: Context, id: String) { save(ctx, list(ctx).filter { it.id != id }) }

    // [P003] WhatsApp took it: it leaves the list, and its fingerprint stays
    @Synchronized
    fun sent(ctx: Context, item: Item, now: Long = System.currentTimeMillis()) {
        val old = read(ctx).optJSONArray("sent") ?: JSONArray()
        val keep = JSONArray().put(JSONObject().put("h", print(item.number, item.text)).put("at", now))
        for (i in 0 until minOf(old.length(), KEEP_SENT - 1)) keep.put(old.opt(i))
        save(ctx, list(ctx).filter { it.id != item.id }, keep)
    }

    // When the very same words last went to this number, or 0
    @Synchronized
    fun sentBefore(ctx: Context, number: String, text: String): Long {
        val a = read(ctx).optJSONArray("sent") ?: return 0L
        val h = print(number, text)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.firstOrNull { it.optString("h") == h }?.optLong("at") ?: 0L
    }

    private fun print(number: String, text: String): String =
        MessageDigest.getInstance("SHA-256").digest((number + "\n" + text).toByteArray()).joinToString("") { "%02x".format(it) }
}
