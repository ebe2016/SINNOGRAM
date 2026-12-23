/*
 * File: MinutesInboxUi.kt
 * Purpose: IN-002 – list and conversation views for Ismail's minutes inbox.
 * What it does: Shows the summary (subject, whose turn, how long it has waited, resolution), highlights threads
 *               that need Ismail, and opens a thread as minutes in order with From, To, date/time, message,
 *               next actor, status and the source-record link. Reply adds a new minute. Close adds an Approved
 *               or Rejected minute. Old minutes are never edited.
 * Created: 2026-12-23
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.widget.LinearLayout
import android.widget.Toast

object MinutesInboxUi {

    class Controller(private val act: Activity) {
        private var host: LinearLayout? = null
        private var openKey: String? = null
        private var snap: MinutesInbox.Snapshot = MinutesInbox.Snapshot(emptyList(), "", false)

        fun mount(container: LinearLayout) {
            host = container
            reload()
        }

        fun openThread(key: String) {
            openKey = key
            render()
        }

        fun onBack(): Boolean {
            if (openKey != null) {
                openKey = null
                render()
                return true
            }
            return false
        }

        private fun reload() {
            snap = try {
                MinutesInboxSources.current().load(act)
            } catch (e: Exception) {
                MinutesInbox.Snapshot(emptyList(), "Minutes inbox", false, e.message ?: "Could not load minutes")
            }
            render()
        }

        private fun render() {
            val root = host ?: return
            root.removeAllViews()
            val thread = snap.threads.firstOrNull { it.key == openKey }
            if (thread != null) renderThread(root, thread) else renderList(root)
        }

        private fun renderList(root: LinearLayout) {
            val banner = UiKit.card(act, "Minutes inbox", "📝")
            banner.addView(UiKit.label(act, snap.sourceLabel, 0.95f, true, UiKit.GREEN_DARK))
            banner.addView(UiKit.label(act, snap.note.ifBlank {
                "One thread per subject. Reply by adding a new minute. Only you close a thread."
            }, 0.85f, false, UiKit.MUTED))
            val need = snap.threads.count { MinutesInbox.needsIsmail(it) }
            banner.addView(UiKit.label(act,
                if (need == 0) "No thread is waiting for you."
                else if (need == 1) "1 thread needs you."
                else "$need threads need you.",
                0.95f, true, if (need > 0) UiKit.RED else UiKit.GREEN_DARK))
            root.addView(banner)

            val summary = UiKit.card(act, "Summary", "📌")
            if (snap.threads.isEmpty()) {
                summary.addView(UiKit.label(act, "No minute threads yet.", 0.9f, false, UiKit.MUTED))
            } else {
                val now = System.currentTimeMillis()
                snap.threads.forEach { t ->
                    summary.addView(UiKit.label(act, MinutesInbox.summaryLine(t, now), 0.85f, false, UiKit.INK))
                }
            }
            root.addView(summary)

            snap.threads.forEach { t -> root.addView(threadRow(t)) }
        }

        private fun threadRow(t: MinutesInbox.Thread): LinearLayout {
            val need = MinutesInbox.needsIsmail(t)
            val card = UiKit.card(act)
            card.background = GradientDrawable().apply {
                setColor(if (need) 0xFFFFF4E5.toInt() else Color.WHITE)
                cornerRadius = UiKit.dp(act, 14).toFloat()
                setStroke(UiKit.dp(act, if (need) 2 else 1), if (need) 0xFFB86E00.toInt() else 0x33128C7E)
            }
            if (need) card.addView(UiKit.label(act, "Your turn", 0.8f, true, 0xFFB86E00.toInt()))
            card.addView(UiKit.label(act, t.subject, 1.05f, true, UiKit.INK))
            val waited = MinutesInbox.waitingLabel(System.currentTimeMillis(), t.last?.atMs ?: 0L, t.last?.at ?: "")
            card.addView(UiKit.label(act,
                "Turn: ${t.nextActor.ifBlank { "nobody" }} · waited $waited · ${t.status}",
                0.85f, false, UiKit.MUTED))
            if (t.nextAction.isNotBlank()) {
                card.addView(UiKit.label(act, t.nextAction, 0.85f, false, UiKit.INK))
            }
            card.isClickable = true
            card.contentDescription = t.subject + ", " + t.status
            card.setOnClickListener { openKey = t.key; render() }
            return card
        }

        private fun renderThread(root: LinearLayout, t: MinutesInbox.Thread) {
            root.addView(UiKit.button(act, "‹ All threads", primary = false) { openKey = null; render() })
            val head = UiKit.card(act, t.subject, "💬")
            head.addView(UiKit.label(act, "Status: ${t.status}", 0.9f, true, UiKit.GREEN_DARK))
            head.addView(UiKit.label(act, "Next: ${t.nextActor.ifBlank { "nobody" }} · ${t.nextAction}", 0.85f, false, UiKit.INK))
            if (t.implementer.isNotBlank()) {
                head.addView(UiKit.label(act, "Implements: ${t.implementer}", 0.85f, false, UiKit.INK))
            }
            if (t.sourceLink.isNotBlank()) {
                val link = UiKit.label(act, "Source record: ${t.sourceLink}", 0.85f, false, UiKit.GREEN)
                link.setOnClickListener {
                    try {
                        act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(t.sourceLink))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                        Toast.makeText(act, "Could not open the source record", Toast.LENGTH_LONG).show()
                    }
                }
                head.addView(link)
            }
            root.addView(head)

            t.minutes.forEach { m -> root.addView(minuteCard(m)) }

            if (!MinutesInbox.isClosed(t.status)) {
                val reply = UiKit.card(act, "Add a minute", "✍")
                reply.addView(UiKit.label(act, "Old minutes stay as they are. Your reply is a new minute.", 0.85f, false, UiKit.MUTED))
                val box = UiKit.input(act, "Your reply", "", lines = 4)
                reply.addView(box)
                reply.addView(UiKit.label(act, "Who acts next", 0.85f, true, UiKit.INK))
                var next = "Grok"
                reply.addView(UiKit.dropdown(act, MinutesInbox.ACTORS.map { it to it }, next) { next = it })
                val action = UiKit.input(act, "What they must do", "Reply with a new minute")
                reply.addView(action)
                reply.addView(UiKit.button(act, "Add reply minute") {
                    try {
                        val now = System.currentTimeMillis()
                        val minute = MinutesInbox.newReply(
                            t, MinutesInbox.OWNER, next, box.text.toString(), next,
                            action.text.toString(), MinutesInbox.formatAt(now), now
                        )
                        MinutesInboxSources.current().appendMinute(act, t.key, minute)
                        reload()
                    } catch (e: Exception) {
                        Toast.makeText(act, e.message ?: "Could not add the minute", Toast.LENGTH_LONG).show()
                    }
                })
                root.addView(reply)

                val close = UiKit.card(act, "Close this thread", "✔")
                close.addView(UiKit.label(act, "Only you close a thread. Closing adds a new minute.", 0.85f, false, UiKit.MUTED))
                val note = UiKit.input(act, "One-sentence resolution", t.resolution, lines = 2)
                close.addView(note)
                val impl = UiKit.input(act, "Who implements if approved", t.nextActor.ifBlank { "Claude" })
                close.addView(impl)
                close.addView(UiKit.button(act, "Close – Approved") {
                    closeThread(t, true, note.text.toString(), impl.text.toString())
                })
                close.addView(UiKit.button(act, "Close – Rejected", primary = false) {
                    closeThread(t, false, note.text.toString(), "")
                })
                root.addView(close)
            }
        }

        private fun minuteCard(m: MinutesInbox.Minute): LinearLayout {
            val card = UiKit.card(act)
            card.addView(UiKit.label(act, "Minute ${m.minuteNo} · ${m.at}", 0.8f, true, UiKit.MUTED))
            card.addView(UiKit.label(act, "From ${m.from}  →  To ${m.to}", 0.9f, true, UiKit.INK))
            card.addView(UiKit.label(act, m.message, 0.95f, false, UiKit.INK))
            card.addView(UiKit.label(act,
                "Next: ${m.nextActor.ifBlank { "nobody" }} · ${m.nextAction}",
                0.85f, false, UiKit.MUTED))
            card.addView(UiKit.label(act, m.status, 0.85f, true, UiKit.GREEN_DARK))
            return card
        }

        private fun closeThread(t: MinutesInbox.Thread, approved: Boolean, note: String, implementer: String) {
            try {
                val now = System.currentTimeMillis()
                val minute = MinutesInbox.newClose(t, approved, note, implementer, MinutesInbox.formatAt(now), now)
                MinutesInboxSources.current().closeThread(act, t.key, minute)
                reload()
            } catch (e: Exception) {
                Toast.makeText(act, e.message ?: "Could not close the thread", Toast.LENGTH_LONG).show()
            }
        }
    }
}
