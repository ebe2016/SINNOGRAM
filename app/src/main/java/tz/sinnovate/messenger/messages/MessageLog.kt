/*
 * File: MessageLog.kt
 * Purpose: The message log (SIN-A15): keeps every WhatsApp message in full as it arrives, so a deleted message can still be read.
 * What it does: Saves each message once in its own database on this phone (never uploaded, never sent to the AI, not in Android's
 *               backup). When WhatsApp replaces a message with "This message was deleted", the kept words stay and get the time of
 *               the deletion. Messages older than the chosen number of days are removed. This file never sends anything.
 * Created: 2026-12-28 (B10)
 */
package tz.sinnovate.messenger

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object MessageLog {
    data class Msg(val id: Long, val chat: String, val group: Boolean, val sender: String, val text: String, val time: Long, val deletedAt: Long)

    private val io = Executors.newSingleThreadExecutor()
    @Volatile private var trimmedAt = 0L
    const val UNREAD = "(deleted before SINNOGRAM could read it)"

    private class Db(ctx: Context) : SQLiteOpenHelper(ctx.applicationContext, "sinno_messages.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("""CREATE TABLE IF NOT EXISTS msg (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                chat_key TEXT NOT NULL,
                chat TEXT NOT NULL,
                is_group INTEGER NOT NULL DEFAULT 0,
                sender TEXT NOT NULL,
                body TEXT NOT NULL,
                time INTEGER NOT NULL,
                day TEXT,
                deleted_at INTEGER NOT NULL DEFAULT 0,
                UNIQUE(chat_key, sender, time, body))""")
            db.execSQL("CREATE INDEX IF NOT EXISTS msg_time ON msg(time)")
            db.execSQL("CREATE INDEX IF NOT EXISTS msg_chat ON msg(chat_key, time)")
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { onCreate(db) }
    }
    @Volatile private var inst: Db? = null
    private fun db(ctx: Context): Db = inst ?: synchronized(this) { inst ?: Db(ctx).also { inst = it } }

    // [P001] What one WhatsApp notification shows now
    fun note(ctx: Context, chatKey: String, chat: String, group: Boolean, lines: List<MessageLogRules.Line>) {
        val app = ctx.applicationContext
        if (lines.isEmpty() || !Prefs(app).mlOn) return
        // an ID number typed during the in-chat registration stays hidden, as in the activity log
        val safe = lines.map { if (group || it.sender == "You") it else it.copy(text = CustomerFlow.maskForLog(app, chatKey, it.text)) }
        io.execute { try { save(app, chatKey, chat, group, safe) } catch (_: Exception) { } }
    }

    private fun save(app: Context, chatKey: String, chat: String, group: Boolean, lines: List<MessageLogRules.Line>) {
        val d = db(app).writableDatabase
        val now = System.currentTimeMillis()
        d.beginTransaction()
        try {
            lines.filter { it.text.isNotBlank() && !MessageLogRules.isDeleted(it.text) }.forEach { insert(d, chatKey, chat, group, it, 0L) }
            for (g in lines.filter { MessageLogRules.isDeleted(it.text) }) {
                val kept = around(d, chatKey, g.time)
                val m = MessageLogRules.match(g, kept, lines)
                if (m != null) { if (m.deletedAt == 0L) d.update("msg", ContentValues().apply { put("deleted_at", now) }, "id = ?", arrayOf(m.id.toString())) }
                else if (kept.none { it.sender == g.sender && it.time == g.time }) insert(d, chatKey, chat, group, g.copy(text = UNREAD), now)
            }
            d.setTransactionSuccessful()
        } finally { d.endTransaction() }
        if (now - trimmedAt > 6 * 3_600_000L) { trimmedAt = now; trim(app) }
    }

    private fun insert(d: SQLiteDatabase, chatKey: String, chat: String, group: Boolean, l: MessageLogRules.Line, deletedAt: Long) {
        d.insertWithOnConflict("msg", null, ContentValues().apply {
            put("chat_key", chatKey); put("chat", chat.take(120)); put("is_group", if (group) 1 else 0); put("sender", l.sender.take(80))
            put("body", l.text.take(20_000)); put("time", l.time); put("deleted_at", deletedAt)
            put("day", SimpleDateFormat("d MMM yyyy dd/MM/yyyy", Locale.US).format(Date(l.time)))
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }

    private fun around(d: SQLiteDatabase, chatKey: String, time: Long): List<MessageLogRules.Kept> =
        d.query("msg", arrayOf("id", "sender", "body", "time", "deleted_at"), "chat_key = ? AND time BETWEEN ? AND ?",
            arrayOf(chatKey, (time - 3 * MessageLogRules.DAY_MS).toString(), (time + 1000).toString()), null, null, "time DESC", "300").use { c ->
            val out = ArrayList<MessageLogRules.Kept>()
            while (c.moveToNext()) out.add(MessageLogRules.Kept(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3), c.getLong(4)))
            out
        }

    // [P002] Messages older than the days Ismail chose are removed
    fun trimSoon(ctx: Context) { val app = ctx.applicationContext; io.execute { try { trim(app) } catch (_: Exception) { } } }
    private fun trim(app: Context) {
        db(app).writableDatabase.delete("msg", "time < ?", arrayOf(MessageLogRules.cutoff(System.currentTimeMillis(), Prefs(app).mlDays).toString()))
    }

    // [P003] Newest first; any word, name or date
    fun find(ctx: Context, words: String, deletedOnly: Boolean, limit: Int = 100): List<Msg> = try {
        val parts = words.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(6)
        val where = (listOf(if (deletedOnly) "deleted_at > 0" else "1 = 1") +
            parts.map { "(body LIKE ? ESCAPE '\\' OR sender LIKE ? ESCAPE '\\' OR chat LIKE ? ESCAPE '\\' OR day LIKE ? ESCAPE '\\')" }).joinToString(" AND ")
        val args = parts.flatMap { p -> val like = "%" + p.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"; listOf(like, like, like, like) }
        db(ctx).readableDatabase.query("msg", arrayOf("id", "chat", "is_group", "sender", "body", "time", "deleted_at"), where, args.toTypedArray(),
            null, null, if (deletedOnly) "deleted_at DESC" else "time DESC", limit.toString()).use { c ->
            val out = ArrayList<Msg>()
            while (c.moveToNext()) out.add(Msg(c.getLong(0), c.getString(1), c.getInt(2) == 1, c.getString(3), c.getString(4), c.getLong(5), c.getLong(6)))
            out
        }
    } catch (_: Exception) { emptyList() }

    fun counts(ctx: Context): Pair<Int, Int> = try {
        db(ctx).readableDatabase.rawQuery("SELECT COUNT(*), COALESCE(SUM(deleted_at > 0), 0) FROM msg", null).use { if (it.moveToFirst()) it.getInt(0) to it.getInt(1) else 0 to 0 }
    } catch (_: Exception) { 0 to 0 }
}
