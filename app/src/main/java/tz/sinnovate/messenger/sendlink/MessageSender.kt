/*
 * File: MessageSender.kt
 * Purpose: SIN-A30 (B19) – sends one message that came by a link, after you pressed Send, and looks whether it went.
 * What it does: Checks first (phone locked, accessibility, a call, quiet hours, other work, two people with one name), writes down that it
 *               tries, and hands the one person to the app's own sender, CustomerSender, as a list of one: it opens the chat, writes the words
 *               and presses Send. Then it looks at WhatsApp: only the verdict SENT takes the message off the waiting list.
 *               CustomerSender.kt itself is not changed (it is protected by the tests).
 * Created: 2026-12-30 (B19)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract

object MessageSender {

    @Volatile var running = false
        private set
    private val main = Handler(Looper.getMainLooper())

    // [P001] The name on this phone for a number: the saved contact first, then the chat SINNOGRAM knows; "" when there is none
    fun savedName(ctx: Context, number: String): String =
        contactName(ctx, number).ifEmpty { chat(ctx, number)?.name?.takeIf { !SavedContact.looksLikeNumber(it) } ?: "" }

    private fun chat(ctx: Context, number: String): ChatStore.Chat? =
        ChatStore(ctx).allPeople().firstOrNull { !it.number.isNullOrBlank() && AudiencePools.sameNumber(it.number, number) }

    private fun contactName(ctx: Context, number: String): String {
        if (!SavedContact.granted(ctx)) return ""
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0)?.trim() else null } ?: ""
        } catch (_: Exception) { "" }
    }

    // [P002] The open chat is recognised by its name, so a name that stands for two numbers could be the wrong person
    private fun shared(ctx: Context, name: String): Boolean {
        if (name.isEmpty()) return false
        fun nine(s: String?) = s?.filter { it.isDigit() }?.takeLast(9)?.takeIf { it.length == 9 }
        val numbers = ChatStore(ctx).allPeople().filter { it.name.equals(name, true) }.mapNotNull { nine(it.number) }.toMutableSet()
        if (SavedContact.granted(ctx)) try {
            ctx.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME}=? COLLATE NOCASE", arrayOf(name), null)?.use { c ->
                while (c.moveToNext()) nine(c.getString(0))?.let { numbers.add(it) }
            }
        } catch (_: Exception) { }
        return numbers.size > 1
    }

    // The WhatsApp the message goes from: the one this chat uses, otherwise Business first (the same choice as WaOpen)
    fun appName(ctx: Context, number: String): String {
        val apps = WaOpen.apps(ctx)
        val pkg = chat(ctx, number)?.pkg
        return (apps.firstOrNull { it.first == pkg } ?: apps.firstOrNull())?.second ?: ""
    }

    // [P003] Called only when you press Send on the screen "Messages to send". Why it did not start, or null when it started
    fun start(ctx: Context, item: MessageBox.Item): String? {
        val app = ctx.applicationContext
        val prefs = Prefs(app)
        if (running || CustomerSender.running) return "Another sending is running."
        if (PhotoReminder.locked(app)) return "The phone is locked."
        if (WaAccessibilityService.instance == null) return "SINNO accessibility is off."
        if (PhotoReminder.inCall(app)) return "You are in a call."
        if (SleepSchedule.skipNote(prefs) != null || SleepSchedule.inQuietHours(prefs)) return "SINNOGRAM is sleeping or in quiet hours."
        if (ChatScan.busy || WaitingScan.busy || PhotoReader.busy || GroupReadSession.reading || GroupAddAfterReply.workActive(app))
            return "SINNOGRAM is using WhatsApp for other work now. Try again in a moment."
        if (MessageLinkRules.number(item.number) != item.number || item.text.isBlank() || item.text.length > MessageLinkRules.MAX_TEXT)
            return "The number or the words are not in order."
        val saved = savedName(app, item.number)
        for (name in setOf(saved, chat(app, item.number)?.name.orEmpty()))
            if (!SavedContact.looksLikeNumber(name) && shared(app, name)) return "\"$name\" stands for more than one number on this phone, so SINNOGRAM could open the wrong chat. Send this one yourself."
        if (!MessageBox.mark(app, item.id, MessageBox.TRYING, "")) return "The phone could not write it down. Is its memory full?"
        running = true
        CustomerSender.startText(app, item.text, listOf(AudiencePools.Member(saved, item.number)))?.let {
            running = false
            MessageBox.mark(app, item.id, MessageBox.WAITING, "")
            return it
        }
        Thread { follow(app, item, saved.ifEmpty { item.number }) }.start()
        return null
    }

    // [P004] Wait for the sender, then look whether the words went
    private fun follow(app: Context, item: MessageBox.Item, label: String) {
        val shown = MessageLinkRules.show(item.number)
        var said = "Not certain whether it went to $shown. Look in the chat."
        try {
            while (CustomerSender.running) Thread.sleep(200)
            val pressed = CustomerSender.status.contains("1 sent")
            fun look(): MessageLinkRules.Verdict {
                val a = WaAccessibilityService.instance
                return MessageLinkRules.verdict(pressed, a?.entryState()?.text, a?.readOpenChat()?.messages?.lastOrNull { it.first }?.second, item.text)
            }
            // WhatsApp needs a moment to empty its message box
            var v = look()
            for (k in 0 until 20) { if (!pressed || v == MessageLinkRules.Verdict.SENT) break; Thread.sleep(250); v = look() }
            when (v) {
                MessageLinkRules.Verdict.SENT -> {
                    said = "Sent: WhatsApp took the message to $shown."
                    MessageBox.sent(app, item)
                    ChatStore(app).log(label, "INFO", "The message above came by a link; you pressed Send")
                }
                MessageLinkRules.Verdict.NOT_SENT -> {
                    said = "Not sent to $shown. The message waits."
                    val why = when {
                        PhotoReminder.locked(app) -> "The phone was locked."
                        WaAccessibilityService.instance == null -> "SINNO accessibility went off."
                        else -> "WhatsApp did not open this chat, Send could not be pressed, or you stopped it. Is the number on WhatsApp?"
                    }
                    MessageBox.mark(app, item.id, MessageBox.WAITING, why)
                    ChatStore(app).log(label, "ERR", "Message from a link not sent: $why")
                }
                MessageLinkRules.Verdict.UNSURE -> {
                    MessageBox.mark(app, item.id, MessageBox.UNSURE, "WhatsApp could not be seen after Send.")
                    ChatStore(app).log(label, "ERR", "Message from a link: not certain whether it went")
                }
            }
        } catch (_: Exception) {
            MessageBox.mark(app, item.id, MessageBox.UNSURE, "It was interrupted.")
        } finally {
            running = false
            main.post { MessageSendActivity.open(WaAccessibilityService.instance ?: app, result = said) }
        }
    }
}
