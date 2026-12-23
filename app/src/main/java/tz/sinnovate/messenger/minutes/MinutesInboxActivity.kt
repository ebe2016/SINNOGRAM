/*
 * File: MinutesInboxActivity.kt
 * Purpose: IN-002 – Ismail's minutes inbox screen, opened from the ☰ modules menu, Home, Search, or a notification.
 * What it does: Hosts the thread list and the conversation view. A notification extra opens that thread so he can
 *               reply there. Existing WhatsApp Inbox screens are not changed.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

class MinutesInboxActivity : Activity() {
    companion object {
        fun open(ctx: Context, threadKey: String? = null) {
            ctx.startActivity(
                Intent(ctx, MinutesInboxActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(MinutesInboxNotify.EXTRA_THREAD, threadKey ?: "")
            )
        }
    }

    private var ui: MinutesInboxUi.Controller? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val c = UiKit.screen(this, "Minutes inbox", onGear = null, onBack = { onBackPressed() })
        ui = MinutesInboxUi.Controller(this).also { it.mount(c) }
        openFrom(intent)
        MinutesInboxNotify.checkSoon(this)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        openFrom(intent)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (ui?.onBack() == true) return
        super.onBackPressed()
    }

    private fun openFrom(intent: Intent?) {
        val key = intent?.getStringExtra(MinutesInboxNotify.EXTRA_THREAD).orEmpty()
        if (key.isNotBlank()) ui?.openThread(key)
    }
}
