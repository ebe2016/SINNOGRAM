/*
 * File: ReferenceDocsUi.kt
 * Purpose: The "Reference documents" card of the Knowledge Center (SIN-A32, drawing verA02).
 * What it does: Upload a file, add a web link, paste text, connect a Google Drive folder, and for each item
 *               view the text, approve, set "use until", replace or delete. Also holds the small file picker
 *               screen, because the floating Smart Reply Studio cannot open a file chooser by itself.
 * Created: 2027-01-02 (B19)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReferenceDocsUi {

    private val main = Handler(Looper.getMainLooper())

    // Run slow work off the screen thread, then say what happened and redraw
    internal fun work(ctx: Context, busy: String, done: String, refresh: () -> Unit, job: () -> Unit) {
        val app = ctx.applicationContext
        Toast.makeText(app, busy, Toast.LENGTH_SHORT).show()
        Thread {
            val r = runCatching(job)
            main.post {
                Toast.makeText(app, r.exceptionOrNull()?.let { "Not done: ${it.message}" } ?: done, Toast.LENGTH_LONG).show()
                runCatching(refresh)
            }
        }.start()
    }

    fun card(ctx: Context, prefs: Prefs, hide: (() -> Unit)?, restore: (() -> Unit)?, refresh: () -> Unit): LinearLayout {
        // The floating studio would cover the file chooser: hide it while choosing, bring it back after
        fun upload(replaceId: String) { hide?.invoke(); pick(ctx, replaceId) { restore?.invoke(); refresh() } }
        ReferenceDocs.lookNow(prefs, refresh)
        val app = ctx.applicationContext
        val c = UiKit.card(ctx, "Reference documents", "📚")
        fun note(s: String) = c.addView(UiKit.label(ctx, s, 0.88f, color = UiKit.MUTED))
        note("Upload what the AI should read before answering: course outlines, fee schedules, guides, laws. " +
            "Nothing is used until you approve its text.")
        c.addView(UiKit.button(ctx, "⬆ Upload file (PDF, Word, text, picture)") { upload("") })
        c.addView(UiKit.button(ctx, "🔗 Add web link", primary = false) {
            form(ctx, "Add web link", listOf("Web address" to "")) { v ->
                work(ctx, "Reading the page…", "Added. Check its text, then Approve.", refresh) {
                    ReferenceDocs.put(app, v[0], "link", ReferenceDocs.readLink(v[0]), v[0])
                }
            }
        })
        c.addView(UiKit.button(ctx, "📝 Paste text", primary = false) {
            form(ctx, "Paste text", listOf("Title" to "", "Text" to "")) { v ->
                work(ctx, "Saving…", "Added. Check its text, then Approve.", refresh) {
                    ReferenceDocs.put(app, v[0].ifBlank { "Pasted text" }, "paste", v[1])
                }
            }
        })
        folder(ctx, prefs, c, refresh)

        val docs = ReferenceDocs.list(ctx)
        if (docs.isEmpty()) note("No documents yet.")
        for (d in docs.sortedByDescending { it.added }) {
            c.addView(UiKit.divider(ctx))
            val state = when {
                d.expired() -> "EXPIRED"
                d.waiting && d.text.isNotBlank() -> "CHANGED – CHECK FIRST (old text still in use)"
                d.waiting -> "CHECK FIRST"
                else -> "IN USE"
            }
            c.addView(UiKit.label(ctx, d.title, 1f, true))
            note("$state · added " + SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date(d.added)) +
                (if (d.until.isNotBlank()) " · use until " + show(d.until) else "") +
                (if (d.kind == "drive") " · from Google folder" else ""))
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false }
            fun add(s: String, onClick: () -> Unit) = row.addView(UiKit.button(ctx, s, primary = false, onClick = onClick),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = UiKit.dp(ctx, 4) })
            add("View text") { view(ctx, d, refresh) }
            if (d.waiting) add("Approve") { view(ctx, d, refresh) }     // approval always shows the text first
            if (d.kind == "file") add("Replace") { upload(d.id) }
            add("Delete") {
                KnowledgeCenterUi.showDialogSafe(ctx, AlertDialog.Builder(ctx).setTitle("Delete ${d.title}?")
                    .setMessage(if (d.kind == "drive") "The AI stops using it. To stop it coming back, also remove the file from the Google folder." else "The AI stops using it.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ -> ReferenceDocs.delete(app, d.id); refresh() }.create())
            }
            c.addView(row)
            c.addView(UiKit.button(ctx, "📅 Use until…", primary = false) {
                form(ctx, "Use until (dd-mm-yyyy, empty = no end)", listOf("dd-mm-yyyy" to (if (d.until.isBlank()) "" else show(d.until)))) { v ->
                    val iso = parse(v[0])
                    if (iso == null) Toast.makeText(app, "Write the date as dd-mm-yyyy", Toast.LENGTH_LONG).show()
                    else { ReferenceDocs.setUntil(app, d.id, iso); refresh() }
                }
            })
        }
        return c
    }

    val CHECK_CHOICES = listOf(15 to "every 15 minutes", 30 to "every 30 minutes", 60 to "every hour",
        180 to "every 3 hours", 360 to "every 6 hours")

    private fun every(mins: Int) = CHECK_CHOICES.firstOrNull { it.first == mins }?.second ?: "every $mins minutes"

    private fun show(iso: String) = iso.split("-").reversed().joinToString("-")

    private fun parse(s: String): String? {
        if (s.isBlank()) return ""
        return try {
            val f = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(f.parse(s.trim())!!)
        } catch (_: Exception) { null }
    }

    private fun folder(ctx: Context, prefs: Prefs, c: LinearLayout, refresh: () -> Unit) {
        val app = ctx.applicationContext
        val d = ReferenceDocs.drive(ctx)
        c.addView(UiKit.sectionHeading(ctx, "📁 Google Drive folder"))
        fun note(s: String) = c.addView(UiKit.label(ctx, s, 0.88f, color = UiKit.MUTED))
        note("Put a file in the folder and it appears below. SINNOGRAM only reads the folder; it never changes or deletes " +
            "anything. Keep public knowledge only, no customer files.")
        fun ask() = form(ctx, "Connect Google folder", listOf("Web app link (ends with /exec)" to "", "Secret code" to "")) { v ->
            work(ctx, "Connecting…", "Connected. New files wait for your approval.", refresh) {
                ReferenceDocs.connect(app, v[0], v[1]); ReferenceDocs.sync(app, prefs)
            }
        }
        if (d == null) { c.addView(UiKit.button(ctx, "🔗 Connect Google folder") { ask() }); return }
        note("CONNECTED: ${d.folder}\n${d.account}\n" +
            (if (d.checked == 0L) "Not checked yet" else "Last checked " + SimpleDateFormat("dd-MM HH:mm", Locale.US).format(Date(d.checked))) +
            " · checks " + every(prefs.driveCheckMinutes) + " (change in Settings › Knowledge for the AI)" + (if (d.error.isNotBlank()) "\nProblem: ${d.error}" else ""))
        c.addView(UiKit.button(ctx, "Check now", primary = false) {
            work(ctx, "Checking the folder…", "Folder checked.", refresh) { ReferenceDocs.sync(app, prefs) }
        })
        c.addView(UiKit.button(ctx, "Change folder", primary = false) { ask() })
        c.addView(UiKit.button(ctx, "Disconnect", primary = false) {
            KnowledgeCenterUi.showDialogSafe(ctx, AlertDialog.Builder(ctx).setTitle("Disconnect the folder?")
                .setMessage("The AI stops using the folder's files. Nothing changes in Google Drive.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Disconnect") { _, _ -> ReferenceDocs.disconnect(app); refresh() }.create())
        })
    }

    // The text the AI will read; approval happens here
    private fun view(ctx: Context, d: ReferenceDocs.Doc, refresh: () -> Unit) {
        val body = ScrollView(ctx).apply {
            addView(UiKit.label(ctx, (if (d.waiting) d.pending else d.text).take(30000), 0.95f).apply {
                val p = UiKit.dp(ctx, 16); setPadding(p, p, p, p); setTextIsSelectable(true)
            })
        }
        val b = AlertDialog.Builder(ctx).setTitle(d.title).setView(body).setNegativeButton("Close", null)
        if (d.waiting) b.setPositiveButton("Approve") { _, _ -> ReferenceDocs.approve(ctx.applicationContext, d.id); refresh() }
        KnowledgeCenterUi.showDialogSafe(ctx, b.create())
    }

    private fun form(ctx: Context, title: String, fields: List<Pair<String, String>>, ok: (List<String>) -> Unit) {
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; val p = UiKit.dp(ctx, 16); setPadding(p, p, p, p) }
        val inputs = fields.map { (hint, value) ->
            UiKit.input(ctx, hint, value, secret = hint == "Secret code", lines = if (hint == "Text") 6 else 1).also { box.addView(it) }
        }
        KnowledgeCenterUi.showDialogSafe(ctx, AlertDialog.Builder(ctx).setTitle(title).setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("OK") { _, _ -> ok(inputs.map { it.text.toString().trim() }) }.create())
    }

    private fun pick(ctx: Context, replaceId: String, done: () -> Unit) {
        RefPickActivity.onDone = done
        ctx.startActivity(Intent(ctx, RefPickActivity::class.java).putExtra("replace", replaceId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

class RefPickActivity : LookActivity() {

    companion object {
        private const val REQ = 9401
        var onDone: (() -> Unit)? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        try {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }, REQ)
        } catch (_: Exception) {
            Toast.makeText(this, "No app to pick a file.", Toast.LENGTH_LONG).show(); finish()
        }
    }

    @Deprecated("Old result API, as used elsewhere in the app")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == REQ && resultCode == Activity.RESULT_OK && uri != null) {
            val app = applicationContext
            val replace = intent.getStringExtra("replace") ?: ""
            val done = onDone ?: {}
            val prefs = Prefs(app)
            // Read while this screen still holds permission for the file
            ReferenceDocsUi.work(this, "Reading the file…", "Added. Check its text, then Approve.", { done(); finish() }) {
                val (name, text) = ReferenceDocs.readUri(app, prefs, uri)
                ReferenceDocs.put(app, name, "file", text, replaceId = replace)
            }
        } else finish()
    }
}
