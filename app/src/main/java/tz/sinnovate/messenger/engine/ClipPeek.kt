/*
 * File: ClipPeek.kt
 * Purpose: A080 – reads text you copied in the last 2 minutes, for the SINNO reply button (answer the copied message).
 * What it does: Android 10+ only lets the app that has the screen focus read the clipboard. So: (1) look at when the
 *               clipboard was last set (allowed from anywhere); (2) if it is under 2 minutes old, try to read it;
 *               (3) if Android refuses, open a see-through screen for an instant to take the focus, read the text and
 *               close it at once, which returns you to WhatsApp. When a WhatsApp chat is already on screen the
 *               see-through screen is skipped, so Reply stays on that chat. Nothing is stored; the text is only used
 *               for that reply.
 *               Android 12+ may show its own "SINNOGRAM pasted from your clipboard" note.
 * Created: 2026-12-14 (A080)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper

object ClipPeek {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var pending: ((String) -> Unit)? = null

    private fun manager(ctx: Context): ClipboardManager? =
        ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    // Is there copied text that is not older than 2 minutes? (the description can be read without focus)
    fun hasFreshText(ctx: Context): Boolean = try {
        val d = manager(ctx)?.primaryClipDescription
        d != null && (d.hasMimeType("text/plain") || d.hasMimeType("text/html")) &&
            ReplyAssist.clipFresh(d.timestamp, System.currentTimeMillis())
    } catch (_: Exception) { false }

    // The copied text, or "" when there is none, it is too old, or Android refuses (no focus)
    fun readNow(ctx: Context): String = try {
        if (!hasFreshText(ctx)) "" else
            manager(ctx)?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim().orEmpty()
    } catch (_: Exception) { "" }

    // Calls back on the main thread with the copied text, or "" (never waits longer than about 2 seconds)
    fun read(ctx: Context, done: (String) -> Unit) {
        val direct = readNow(ctx)
        if (direct.isNotEmpty()) return done(direct)
        if (!hasFreshText(ctx)) return done("")
        // ClipPeekActivity takes the screen away from WhatsApp (the chat number disappears, then comes back).
        // If the chat is already open, stay there and skip the clipboard rather than leaving the chat.
        if (WaAccessibilityService.instance?.readOpenChat() != null) return done("")
        pending = done
        try {
            ctx.startActivity(Intent(ctx, ClipPeekActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS))
        } catch (_: Exception) {
            deliver(""); return
        }
        main.postDelayed({ deliver("") }, 2000L)
    }

    internal fun deliver(text: String) {
        val cb = pending ?: return
        pending = null
        main.post { cb(text) }
    }
}

// See-through, takes the focus for an instant, reads the clipboard and closes
class ClipPeekActivity : LookActivity() {
    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overridePendingTransition(0, 0)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !done) {
            done = true
            ClipPeek.deliver(ClipPeek.readNow(this))
            finish()
            overridePendingTransition(0, 0)
        }
    }

    override fun onPause() {
        super.onPause()
        if (!done) { done = true; ClipPeek.deliver(""); finish() }
    }
}
