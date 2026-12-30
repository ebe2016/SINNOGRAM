/*
 * File: MessageLinkActivity.kt
 * Purpose: SIN-A30 (B19) – the door that SVT opens to hand over a message: the link sinnogram://send-message.
 * What it does: Reads the link (MessageLinkRules), puts the message on the waiting list (MessageBox) and shows it. It never sends and
 *               never opens WhatsApp: any app or web page can open this door. A link that is not in order is refused with the reason.
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

import android.content.Intent
import android.os.Bundle

class MessageLinkActivity : LookActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // [MessageLink_P001] Read, keep, show, leave. After a turn of the phone the link is not read a second time
        if (savedInstanceState == null) {
            val p = MessageLinkRules.parse(if (intent?.action == Intent.ACTION_VIEW) intent.dataString else null)
            val id = if (p.error.isEmpty()) MessageBox.add(this, p.number, p.text) else null
            val why = when {
                p.error.isNotEmpty() -> p.error
                id == null -> "The message was not kept: ${MessageLinkRules.MAX_WAITING} messages wait already. Send or delete one, then open the link again."
                else -> ""
            }
            MessageSendActivity.open(this, id ?: "", why)
        }
        finish()
    }
}
