/*
 * File: FindingActions.kt
 * Purpose: Command options on a reply-review "Material mistake" sheet (A094, SIN-A06): a ⋮ menu beside the
 *          title and beside each part (Customer wrote, SINNOGRAM replied, Why it is wrong, Better reply,
 *          Suggested instruction line), and Archive at the bottom.
 * What it does:
 *   - Copy · Edit (Better reply and Suggested instruction line; the edited text is kept with the finding and is what
 *     the other actions use) · Comment (your notes, dated, listed on the sheet) · Ask AI (ask a question about this
 *     mistake; the answer shows with Copy and Send to Instructions Centre) · Send to Instructions Centre (a proposal
 *     in Knowledge Center → Your Proposals; it gets its permanent number INS-NNNN when you accept it there) · Send to
 *     development (a row in the "11 Feature requests" sheet with the finding's details) · Send to chat (opens the
 *     customer's WhatsApp chat with the text typed in – you press Send yourself) · Share.
 *   - Archive: the finding leaves the open list and the 🔔 count but is kept; "Archived" lists them with Unarchive.
 *   - Every action is written to the finding's history (shown at the bottom of the sheet).
 *   - Stored in files/finding_extras.json (edits, comments, history, archived), so the review files are unchanged.
 * Created: 2026-12-21 (A094)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object FindingActions {

    const val P_CUSTOMER = "customer"
    const val P_REPLY = "reply"
    const val P_WHY = "why"
    const val P_BETTER = "better"
    const val P_RULE = "rule"
    const val P_ALL = "all"

    // menu items (also used by the test)
    val MENU = listOf("Copy", "Edit", "Comment", "Ask AI", "Send to Instructions Centre", "Send to development", "Send to chat", "Share")

    private const val FILE = "finding_extras.json"
    private val lock = Any()
    private val main = Handler(Looper.getMainLooper())

    // ---------------- storage ----------------

    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, FILE)
    private fun all(ctx: Context): JSONObject = file(ctx).let { if (it.exists()) runCatching { JSONObject(it.readText()) }.getOrElse { JSONObject() } else JSONObject() }
    private fun of(ctx: Context, id: String): JSONObject = all(ctx).optJSONObject(id) ?: JSONObject()
    private fun put(ctx: Context, id: String, change: (JSONObject) -> Unit) = synchronized(lock) {
        val a = all(ctx); val o = a.optJSONObject(id) ?: JSONObject()
        change(o); a.put(id, o); file(ctx).writeText(a.toString())
    }

    fun isArchived(ctx: Context, id: String): Boolean = of(ctx, id).optBoolean("archived")
    fun setArchived(ctx: Context, id: String, on: Boolean) {
        put(ctx, id) { it.put("archived", on) }
        log(ctx, id, if (on) "Archived" else "Unarchived")
        AiAlerts.changed()
    }
    fun archivedIds(ctx: Context): Set<String> {
        val a = all(ctx); val out = HashSet<String>()
        a.keys().forEach { k -> if (a.optJSONObject(k)?.optBoolean("archived") == true) out.add(k) }
        return out
    }

    fun edited(ctx: Context, id: String, part: String): String? = of(ctx, id).optString("edit_$part").ifBlank { null }
    fun setEdited(ctx: Context, id: String, part: String, text: String) {
        put(ctx, id) { it.put("edit_$part", text.trim()) }
        log(ctx, id, "Edited ${label(part)}")
    }

    data class Note(val at: Long, val text: String)
    fun comments(ctx: Context, id: String): List<Note> = of(ctx, id).optJSONArray("comments")?.let { a ->
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Note(it.optLong("t"), it.optString("x")) }
    } ?: emptyList()
    fun addComment(ctx: Context, id: String, part: String, text: String) {
        put(ctx, id) { o ->
            val a = o.optJSONArray("comments") ?: JSONArray()
            a.put(JSONObject().put("t", System.currentTimeMillis()).put("x", (if (part == P_ALL) "" else "[${label(part)}] ") + text.trim()))
            o.put("comments", a)
        }
        log(ctx, id, "Comment on ${label(part)}")
    }

    fun history(ctx: Context, id: String): List<Note> = of(ctx, id).optJSONArray("log")?.let { a ->
        (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Note(it.optLong("t"), it.optString("x")) }
    } ?: emptyList()
    fun log(ctx: Context, id: String, what: String) = put(ctx, id) { o ->
        val a = o.optJSONArray("log") ?: JSONArray()
        a.put(JSONObject().put("t", System.currentTimeMillis()).put("x", what))
        while (a.length() > 40) a.remove(0)
        o.put("log", a)
    }

    // ---------------- text of each part ----------------

    fun label(part: String): String = when (part) {
        P_CUSTOMER -> "Customer wrote"; P_REPLY -> "SINNOGRAM replied"; P_WHY -> "Why it is wrong"
        P_BETTER -> "Better reply"; P_RULE -> "Suggested instruction line"; else -> "the whole finding"
    }

    fun canEdit(part: String) = part == P_BETTER || part == P_RULE

    fun text(ctx: Context, m: ReplyReviewLogic.Item, part: String): String = when (part) {
        P_CUSTOMER -> m.customer
        P_REPLY -> m.reply
        P_WHY -> m.why
        P_BETTER -> edited(ctx, m.id, P_BETTER) ?: m.corrected
        P_RULE -> edited(ctx, m.id, P_RULE) ?: m.suggestion
        else -> summary(ctx, m)
    }

    fun summary(ctx: Context, m: ReplyReviewLogic.Item): String = listOf(
        "Material mistake: " + ReplyReviewLogic.categoryLabel(m.category),
        "Chat: " + m.chat + " · " + m.provider + " (" + m.model + ") · " + m.source,
        "Customer wrote: " + m.customer,
        "SINNOGRAM replied: " + m.reply,
        "Why it is wrong: " + m.why,
        "Better reply: " + text(ctx, m, P_BETTER),
        "Suggested instruction line: " + text(ctx, m, P_RULE)
    ).filter { !it.endsWith(": ") }.joinToString("\n")

    // ---------------- the ⋮ menu ----------------

    // [P001] ⋮ button for one part (or the whole finding)
    fun dots(act: Activity, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit): View =
        android.widget.TextView(act).apply {
            text = "⋮"
            textSize = 22f
            contentDescription = "More options for " + label(part)
            setPadding(UiKit.space(act, 12), 0, UiKit.space(act, 6), 0)
            setTextColor(UiKit.GREEN_DARK)
            setOnClickListener { v -> menu(act, v, m, part, refresh) }
        }

    private fun menu(act: Activity, anchor: View, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit) {
        val pm = PopupMenu(act, anchor)
        MENU.forEachIndexed { i, t ->
            if (t == "Edit" && !(canEdit(part) || part == P_ALL)) return@forEachIndexed
            if (t == "Send to chat" && part == P_WHY) return@forEachIndexed
            pm.menu.add(0, i, i, t)
        }
        pm.setOnMenuItemClickListener { item -> run(act, m, part, MENU[item.itemId], refresh); true }
        pm.show()
    }

    // [P002] One command
    fun run(act: Activity, m: ReplyReviewLogic.Item, part: String, cmd: String, refresh: () -> Unit) {
        // the whole-finding menu acts on the Better reply for Edit / Send to chat, on the rule line for Instructions
        val target = when {
            part != P_ALL -> part
            cmd == "Edit" || cmd == "Send to chat" -> P_BETTER
            cmd == "Send to Instructions Centre" -> P_RULE
            else -> P_ALL
        }
        val txt = text(act, m, target)
        when (cmd) {
            "Copy" -> copy(act, txt)
            "Edit" -> edit(act, m, target, refresh)
            "Comment" -> comment(act, m, part, refresh)
            "Ask AI" -> ask(act, m, part, refresh)
            "Send to Instructions Centre" -> toInstructions(act, m, target, txt, refresh)
            "Send to development" -> toDevelopment(act, m, part, refresh)
            "Send to chat" -> toChat(act, m, txt, refresh)
            "Share" -> share(act, if (part == P_ALL) summary(act, m) else label(part) + ":\n" + txt)
        }
    }

    private fun copy(act: Activity, t: String) {
        try {
            (act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SINNOGRAM", t))
            Toast.makeText(act, "Copied", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) { }
    }

    private fun share(act: Activity, t: String) {
        try {
            act.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "SINNOGRAM reply review").putExtra(Intent.EXTRA_TEXT, t), "Share"))
        } catch (_: Exception) { }
    }

    private fun textDialog(act: Activity, title: String, hint: String, value: String, ok: String, onOk: (String) -> Unit) {
        val input = UiKit.input(act, hint, value, lines = 5)
        val wrap = LinearLayout(act).apply { val p = UiKit.space(act, 16); setPadding(p, p / 2, p, 0); addView(input) }
        val d = AlertDialog.Builder(act).setTitle(title).setView(wrap).setNegativeButton("Cancel", null).setPositiveButton(ok, null).create()
        d.setOnShowListener {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val v = input.text.toString().trim()
                if (v.isEmpty()) Toast.makeText(act, "Write something first", Toast.LENGTH_SHORT).show() else { d.dismiss(); onOk(v) }
            }
        }
        d.show()
    }

    private fun edit(act: Activity, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit) =
        textDialog(act, "Edit – " + label(part), label(part), text(act, m, part), "Save") { v ->
            setEdited(act, m.id, part, v); Toast.makeText(act, "Saved", Toast.LENGTH_SHORT).show(); refresh()
        }

    private fun comment(act: Activity, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit) =
        textDialog(act, "Comment – " + label(part), "Your comment", "", "Save comment") { v ->
            addComment(act, m.id, part, v); Toast.makeText(act, "Comment saved", Toast.LENGTH_SHORT).show(); refresh()
        }

    // [P003] Ask the AI about this mistake; the answer can be copied or sent to the Instructions Centre
    private fun ask(act: Activity, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit) =
        textDialog(act, "Ask AI – " + label(part), "Your question (e.g. why was this wrong? what rule would prevent it?)", "", "Ask") { q ->
            Toast.makeText(act, "Asking the AI…", Toast.LENGTH_SHORT).show()
            val app = act.applicationContext
            Thread {
                val ans = try {
                    val system = "You help the owner of SINNOGRAM (a WhatsApp auto-reply assistant for Sinnovate Institute) understand " +
                        "a mistake found in one of its replies. Answer briefly and plainly. If asked for an instruction line, give ONE " +
                        "short line the owner can add to the AI's instructions. Do not invent course facts."
                    AiClient.askWithFallback(Prefs(app), system, listOf(AiClient.Msg("user",
                        summary(app, m) + "\n\nThe owner asks about " + label(part) + ": " + q))).second.trim()
                } catch (e: Exception) { "" }
                main.post {
                    if (act.isFinishing) return@post
                    if (ans.isEmpty()) { Toast.makeText(act, "The AI did not answer. Check AI setup and try again.", Toast.LENGTH_LONG).show(); return@post }
                    log(act, m.id, "Asked AI: " + q.take(80))
                    AlertDialog.Builder(act).setTitle("AI answer").setMessage(ans)
                        .setPositiveButton("Copy") { _, _ -> copy(act, ans) }
                        .setNeutralButton("Send to Instructions Centre") { _, _ -> toInstructions(act, m, P_RULE, ans, refresh) }
                        .setNegativeButton("Close", null).show()
                }
            }.start()
        }

    // [P004] A proposal in Knowledge Center → Your Proposals; numbered INS-NNNN when accepted there
    private fun toInstructions(act: Activity, m: ReplyReviewLogic.Item, part: String, t: String, refresh: () -> Unit) {
        if (t.isBlank()) { Toast.makeText(act, "There is no text to send.", Toast.LENGTH_SHORT).show(); return }
        val p = KnowledgeCenterStore.addProposalFromFinding(act, t, m.id, "From reply review: " + ReplyReviewLogic.categoryLabel(m.category) +
            " (" + m.chat + ")" + (if (part != P_RULE) " – " + label(part) else ""))
        log(act, m.id, "Sent to Instructions Centre (proposal ${p.id})")
        AlertDialog.Builder(act).setTitle("Sent to Instructions Centre")
            .setMessage("It is in Knowledge Center → Your Proposals. Accept it there and it gets its permanent number (next: " +
                KnowledgeCenterStore.nextRuleNumber(act) + ") and goes into the AI's instructions.")
            .setPositiveButton("OK", null).show()
        refresh()
    }

    // [P005] A row in the "11 Feature requests" sheet (for the developers)
    private fun toDevelopment(act: Activity, m: ReplyReviewLogic.Item, part: String, refresh: () -> Unit) =
        textDialog(act, "Send to development", "What should be fixed or built? (optional details)",
            "Please fix: SINNOGRAM made this mistake (" + ReplyReviewLogic.categoryLabel(m.category) + ").", "Send") { note ->
            val app = act.applicationContext
            Toast.makeText(act, "Sending…", Toast.LENGTH_SHORT).show()
            Thread {
                val r = FeatureRequest.sendText(app, "[Reply review finding ${m.id} – ${label(part)}]\n" + note + "\n\n" + summary(app, m))
                main.post {
                    if (act.isFinishing) return@post
                    if (r.ok) { log(act, m.id, "Sent to development (row ${r.row})"); refresh() }
                    Toast.makeText(act, if (r.ok) "Sent to development (Feature requests, row ${r.row})" else r.message, Toast.LENGTH_LONG).show()
                }
            }.start()
        }

    // [P006] Open the customer's chat with the text typed in – never sent automatically
    private fun toChat(act: Activity, m: ReplyReviewLogic.Item, t: String, refresh: () -> Unit) {
        if (t.isBlank()) { Toast.makeText(act, "There is no text to send.", Toast.LENGTH_SHORT).show(); return }
        if (m.number != null) WaOpen.open(act, m.number, m.pkg, t)
        else { copy(act, t); WaOpen.openByName(act, m.chat); Toast.makeText(act, "Copied – paste it in the chat", Toast.LENGTH_LONG).show() }
        log(act, m.id, "Opened in the chat (typed in, not sent)")
        refresh()
    }
}
