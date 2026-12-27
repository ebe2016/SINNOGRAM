/*
 * File: ProjectThreadActivity.kt
 * Purpose: SIN-A08.02 – one thread as minutes, with Approve, Write an answer and Reject; also starts a new thread.
 * What it does: Shows whose turn it is, who does the work, who checks it, and the numbered minutes from the project's own
 *               sheet. Approve, Accept and Reject always ask once more and say where the answer is saved. An answer is only
 *               called saved after the sheet confirmed it; if sending fails, the words stay and can be sent again
 *               without being written twice. Opened from the Bell, a project, Home or a notification. PIN lock applies.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-27 (B08): approve from SINNOGRAM (SIN-A13) – "Sign in with Google" once (the owner's account), then every
 *          save asks for the fingerprint or the phone's PIN and carries a fresh Google sign-in that the script checks.
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class ProjectThreadActivity : LookActivity() {
    companion object {
        const val EXTRA_PROJECT = "project"
        const val EXTRA_THREAD = "thread"
        const val EXTRA_NEW = "new_thread"
        private const val M = ViewGroup.LayoutParams.MATCH_PARENT
        private const val W = ViewGroup.LayoutParams.WRAP_CONTENT

        fun intent(ctx: Context, project: String, thread: String): Intent = Intent(ctx, ProjectThreadActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_PROJECT, project).putExtra(EXTRA_THREAD, thread)
        fun open(ctx: Context, project: String, thread: String) = ctx.startActivity(intent(ctx, project, thread))
        fun openNew(ctx: Context, project: String) = ctx.startActivity(intent(ctx, project, "").putExtra(EXTRA_NEW, true))
    }

    // An answer being written: kept with its client id until the sheet confirms it
    private class Draft(val kind: String) { var text = ""; var next = ""; val client = UUID.randomUUID().toString() }
    private val drafts = HashMap<String, Draft>()
    private var sending = false
    private var dialog: AlertDialog? = null
    private val redraw: () -> Unit = { if (!isFinishing) draw() }

    private val project get() = intent?.getStringExtra(EXTRA_PROJECT).orEmpty()
    private val threadId get() = intent?.getStringExtra(EXTRA_THREAD).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Look.sync(this)
        ProjectSheets.watch(redraw)
        if (ProjectSheets.board == null) ProjectSheets.refresh(this)
        draw()
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_NEW, false)) write("New thread", null)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        drafts.clear()
        draw()
        if (intent?.getBooleanExtra(EXTRA_NEW, false) == true) write("New thread", null)
    }

    override fun onDestroy() {
        ProjectSheets.unwatch(redraw)
        dialog?.dismiss()
        super.onDestroy()
    }

    private fun dp(v: Int) = UiKit.dp(this, v)

    private fun draw() {
        val p = ProjectSheets.board?.project(project)
        val i = p?.items?.firstOrNull { it.id == threadId }
        val root = ProjectsUi.column(this).apply { setBackgroundColor(Look.ground); fitsSystemWindows = true }
        val head = ProjectsUi.rowOf(this).apply { setBackgroundColor(Look.head); setPadding(dp(6), dp(8), dp(16), dp(8)) }
        head.addView(android.widget.ImageButton(this).apply {
            setImageResource(R.drawable.ic_back); setColorFilter(Look.headInk); setBackgroundColor(Color.TRANSPARENT)
            contentDescription = "Back"; setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        head.addView(ProjectsUi.words(this, p?.let { "${it.code} · ${it.name}" } ?: "Project", 0.5f, Look.headInk, heading = true, lines = 1), LinearLayout.LayoutParams(0, W, 1f))
        head.addView(ProjectsUi.words(this, "Saved in the sheet", -2.5f, Look.headSub).apply { setPadding(dp(8), 0, 0, 0) })
        root.addView(head, LinearLayout.LayoutParams(M, W))
        if (Look.headLine != Look.head) root.addView(View(this).apply { setBackgroundColor(Look.headLine) }, LinearLayout.LayoutParams(M, dp(2)))

        val scroll = ScrollView(this)
        val body = ProjectsUi.column(this).apply { setPadding(dp(16), dp(14), dp(16), dp(20)) }
        scroll.addView(body, FrameLayout.LayoutParams(M, W))
        root.addView(scroll, LinearLayout.LayoutParams(M, 0, 1f))
        if (i != null) { sheet(body, p, i); if (!ProjectBoard.isClosed(i)) root.addView(buttons(i), LinearLayout.LayoutParams(M, W)) }
        else body.addView(ProjectsUi.panel(this).apply {
            val reading = ProjectSheets.loading
            addView(ProjectsUi.words(this@ProjectThreadActivity, if (reading) "Reading the sheet…" else if (threadId.isEmpty()) "New thread" else "This thread is not here", 1f, heading = true))
            if (!reading) addView(ProjectsUi.words(this@ProjectThreadActivity, if (threadId.isEmpty()) "It is saved in this project's own sheet." else
                ProjectSheets.error.ifBlank { "It may have been moved or renamed in the sheet." }, -1f, Look.sub), ProjectsUi.wide(top = dp(4)))
            if (!reading) addView(ProjectsUi.action(this@ProjectThreadActivity, if (threadId.isEmpty()) "Write it" else "Read again") {
                if (threadId.isEmpty()) write("New thread", null) else ProjectSheets.refresh(this@ProjectThreadActivity) }, ProjectsUi.wide(top = dp(12)))
        }, ProjectsUi.wide())
        UiKit.attachRoot(this, root)
    }

    // [P001] The minutes sheet
    private fun sheet(body: LinearLayout, p: ProjectBoard.Project, i: ProjectBoard.Item) {
        val today = ProjectSheets.today()
        val s = ProjectsUi.panel(this, 20, 18)
        s.addView(ProjectsUi.words(this, "Minutes, " + i.showId, -1f, Look.sub), ProjectsUi.wide())
        s.addView(ProjectsUi.words(this, i.title, 4f, heading = true), ProjectsUi.wide(top = dp(4), bottom = dp(12)))
        s.addView(View(this).apply { setBackgroundColor(Look.ink) }, LinearLayout.LayoutParams(M, dp(2)))
        fun fact(name: String, value: String, brand: Boolean = false) {
            val r = LinearLayout(this).apply { setPadding(0, dp(6), 0, 0) }
            r.addView(ProjectsUi.words(this, name, 0f, Look.sub), LinearLayout.LayoutParams(dp(96), W))
            r.addView(ProjectsUi.words(this, value, 0f, if (brand) Look.brandText else Look.ink, bold = true), LinearLayout.LayoutParams(0, W, 1f))
            s.addView(r, ProjectsUi.wide())
        }
        fact("Turn", ProjectBoard.turnOf(i, today), true)
        fact("Does it", i.ai.ifBlank { "Not named" })
        fact("Checks it", i.reviewer.ifBlank { "Not named" })
        if (i.due.isNotBlank()) fact("Due", i.due)
        fact("Now", listOf(i.status, i.approval).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Open" })
        s.addView(View(this).apply { setBackgroundColor(Look.edge) }, LinearLayout.LayoutParams(M, dp(1)).apply { topMargin = dp(12) })
        var n = 0
        fun entry(who: String, tag: String, text: String) {
            if (text.isBlank()) return
            n += 1
            if (n > 1) s.addView(ProjectsUi.hair(this))
            val r = LinearLayout(this).apply { setPadding(0, dp(12), 0, dp(12)) }
            r.addView(ProjectsUi.words(this, "$n", 0f, Look.brandText, heading = true), LinearLayout.LayoutParams(dp(30), W))
            val col = ProjectsUi.column(this)
            val top = ProjectsUi.rowOf(this)
            top.addView(ProjectsUi.words(this, who, 0f, bold = true), LinearLayout.LayoutParams(0, W, 1f))
            top.addView(ProjectsUi.words(this, tag, -2f, Look.sub))
            col.addView(top, ProjectsUi.wide(bottom = dp(2)))
            val t = ProjectsUi.words(this, text, 0f)
            if (text.length > 420) {
                t.maxLines = 7; t.ellipsize = android.text.TextUtils.TruncateAt.END
                col.addView(t)
                val more = ProjectsUi.words(this, "Show all", -1f, Look.brandText, bold = true).apply { minHeight = dp(44); gravity = Gravity.CENTER_VERTICAL }
                more.setOnClickListener { t.maxLines = Int.MAX_VALUE; more.visibility = View.GONE }
                col.addView(more)
            } else col.addView(t)
            r.addView(col, LinearLayout.LayoutParams(0, W, 1f))
            s.addView(r, ProjectsUi.wide())
        }
        val fromPhone = i.minutes.firstOrNull()?.kind == "New thread"
        if (!fromPhone) {
            entry("The work", "What is asked", i.scope)
            entry(i.ai.ifBlank { "The AI" }, i.capability.ifBlank { i.receiptStatus.ifBlank { "Reply" } }, i.receipt)
            entry("Why", "Reason", i.why)
            entry("Concerns", "Open points", i.blockers)
            entry("Done when", "The test", i.criteria)
            entry("Result", "So far", listOf(i.outcome, i.evidence).filter { it.isNotBlank() }.joinToString("\n"))
            entry("Decision", "On record", i.decision)
            entry("Next", "To do", i.next)
        }
        i.minutes.forEach { m -> entry(if (m.from.equals(ProjectBoard.OWNER, true)) "You" else m.from, listOf(m.kind, m.at).filter { it.isNotBlank() }.joinToString(" · "), m.text) }
        body.addView(s, ProjectsUi.wide())
        if (p.url.isNotBlank()) body.addView(ProjectsUi.action(this, "Open sheet", 1) { ProjectsUi.openLink(this, p.url) }, ProjectsUi.wide(top = dp(12)))
        body.addView(ProjectsUi.words(this, ProjectsUi.readLine(this), -2f, Look.sub).apply { gravity = Gravity.CENTER }, ProjectsUi.wide(top = dp(10)))
    }

    // [P002] The three answers
    private fun buttons(i: ProjectBoard.Item): View {
        val need = ProjectBoard.needOf(i, ProjectSheets.today())
        val col = ProjectsUi.column(this).apply { setBackgroundColor(Look.card); setPadding(dp(16), dp(12), dp(16), dp(14)); elevation = dp(8).toFloat() }
        if (sending) { col.addView(ProjectsUi.words(this, "Saving in the sheet…", 0f, Look.sub).apply { gravity = Gravity.CENTER; minHeight = dp(48) }, ProjectsUi.wide()); return col }
        if (!ProjectSheets.canWrite) {
            // B08 (SIN-A13): the script is set up for Google sign-in, so approve here after signing in once
            if (ProjectSheets.signInClient.isNotBlank() && ProjectSheets.atomic) {
                col.addView(ProjectsUi.words(this, "Approve here: sign in once with the Google account that owns the sheets. Each approval then asks for your fingerprint or phone PIN.", 0f, Look.sub), ProjectsUi.wide(bottom = dp(8)))
                if (ProjectSheets.signInError.isNotBlank())
                    col.addView(ProjectsUi.words(this, ProjectSheets.signInError, -1f, Color.rgb(176, 42, 42)), ProjectsUi.wide(bottom = dp(8)))
                col.addView(ProjectsUi.action(this, "Sign in with Google") { signIn() }, ProjectsUi.wide(bottom = dp(10)))
                col.addView(ProjectsUi.action(this, "Open source sheet instead", 1) { openOwnerSheet() }, ProjectsUi.wide())
                return col
            }
            col.addView(ProjectsUi.words(this, "Owner Google sign-in required to write or approve.", 0f, Look.sub), ProjectsUi.wide(bottom = dp(8)))
            col.addView(ProjectsUi.action(this, "Open source sheet to record a decision") { openOwnerSheet() }, ProjectsUi.wide())
            return col
        }
        if (need == ProjectBoard.Need.APPROVE || need == ProjectBoard.Need.ACCEPT)
            col.addView(ProjectsUi.action(this, if (need == ProjectBoard.Need.ACCEPT) "Accept the work" else "Approve") {
                write(if (need == ProjectBoard.Need.ACCEPT) "Accepted" else "Approved", i)
            }, ProjectsUi.wide(bottom = dp(10)))
        val r = LinearLayout(this)
        r.addView(ProjectsUi.action(this, "Write an answer", 1) { write("Answer", i) }, LinearLayout.LayoutParams(0, M, 1f))
        if (need == ProjectBoard.Need.APPROVE) r.addView(ProjectsUi.action(this, "Reject", 1) { write("Rejected", i) }, LinearLayout.LayoutParams(0, M, 1f).apply { leftMargin = dp(10) })
        col.addView(r, ProjectsUi.wide())
        return col
    }

    // [P003] B08 (SIN-A13): sign in once; the sheet script checks the account with Google
    private fun signIn() {
        OwnerSignIn.get(this, ProjectSheets.signInClient, false) { token, err ->
            if (isFinishing || isDestroyed) return@get
            if (token == null) { Toast.makeText(this, err ?: "Google sign-in did not work", Toast.LENGTH_LONG).show(); return@get }
            ProjectSheets.useToken(this, token)
            Toast.makeText(this, "Signed in as ${ProjectSheets.signedInAs()}. Checking with the sheet…", Toast.LENGTH_LONG).show()
            ProjectSheets.refresh(this)
        }
    }

    // Fingerprint or PIN, then a fresh Google sign-in; "" when the script has no Google sign-in (the old browser route)
    private fun authorize(what: String, done: (String) -> Unit) {
        OwnerCheck.confirm(this, what) { ok, err ->
            if (isFinishing || isDestroyed) return@confirm
            if (!ok) { Toast.makeText(this, "Not saved. ${err ?: ""}".trim(), Toast.LENGTH_LONG).show(); draw(); return@confirm }
            if (ProjectSheets.signInClient.isBlank()) { done(""); return@confirm }
            OwnerSignIn.fresh(this, ProjectSheets.signInClient) { token, e ->
                if (isFinishing || isDestroyed) return@fresh
                if (token == null) { Toast.makeText(this, "Not saved. ${e ?: "Google sign-in did not work"}", Toast.LENGTH_LONG).show(); draw(); return@fresh }
                ProjectSheets.useToken(this, token)
                done(token)
            }
        }
    }

    // Android 8.x: the phone's PIN screen answers here
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!OwnerCheck.onResult(requestCode, resultCode)) super.onActivityResult(requestCode, resultCode, data)
    }

    // [P004] Confirm and write; the words stay here until the sheet says they are saved
    private fun openOwnerSheet() {
        val url = ProjectSheets.board?.project(project)?.url.orEmpty()
        if (url.isNotBlank()) ProjectsUi.openLink(this, url)
        else Toast.makeText(this, "Read the project sheet first", Toast.LENGTH_LONG).show()
    }

    private fun write(kind: String, i: ProjectBoard.Item?) {
        if (!ProjectSheets.canWrite) {
            AlertDialog.Builder(this).setTitle("Owner Google sign-in required")
                .setMessage("The connection code only reads the sheets. Open the source sheet and sign in to record your answer or decision.")
                .setPositiveButton("Open source sheet") { _, _ -> openOwnerSheet() }
                .setNegativeButton("Cancel", null).show()
            return
        }
        val key = kind + "|" + (i?.id ?: "")
        val d = drafts.getOrPut(key) { Draft(kind).apply { next = i?.let { if (ProjectBoard.needOf(it, ProjectSheets.today()) == ProjectBoard.Need.ACCEPT && kind == "Accepted") "" else it.ai } ?: "Claude" } }
        val sheetName = ProjectSheets.board?.project(project)?.name ?: "project"
        val box = ProjectsUi.column(this).apply { setPadding(dp(22), dp(10), dp(22), 0) }
        box.addView(ProjectsUi.words(this, when (kind) {
            "Approved" -> "Your yes is saved in the $sheetName sheet. ${d.next.ifBlank { "The AI" }} may then start. It does not release anything by itself."
            "Accepted" -> "This closes the thread in the $sheetName sheet as accepted work."
            "Rejected" -> "Your no is saved in the $sheetName sheet. Say why, so the AIs know what to change."
            "New thread" -> "It is saved in the $sheetName sheet with its own number."
            else -> "It is saved as a new minute. Older minutes are never changed."
        }, -1f, Look.sub), ProjectsUi.wide(bottom = dp(8)))
        val must = kind == "Answer" || kind == "New thread"
        val input = EditText(this).apply {
            hint = if (must) "Write here" else "Add a word (you can leave this empty)"
            setText(d.text); minLines = if (must) 4 else 2; gravity = Gravity.TOP
            setTextSize(TypedValue.COMPLEX_UNIT_SP, UiKit.textSize(this@ProjectThreadActivity))
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            filters = arrayOf(android.text.InputFilter.LengthFilter(4000))
        }
        box.addView(input, ProjectsUi.wide())
        if (must) {
            box.addView(ProjectsUi.words(this, "Who acts next", -1f, bold = true), ProjectsUi.wide(top = dp(8)))
            val who = (listOf(i?.ai.orEmpty(), "Claude", "ChatGPT", "Grok", ProjectBoard.OWNER)).filter { it.isNotBlank() }.distinct()
            box.addView(UiKit.dropdown(this, who.map { it to (if (it == ProjectBoard.OWNER) "Me" else it) }, d.next) { d.next = it })
        }
        val dlg = AlertDialog.Builder(this)
            .setTitle(when (kind) { "Approved" -> "Approve this?"; "Accepted" -> "Accept the work?"; "Rejected" -> "Reject this?"; "New thread" -> "New thread"; else -> "Write an answer" })
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton(when (kind) { "Approved" -> "Yes, approve"; "Accepted" -> "Yes, accept"; "Rejected" -> "Reject"; else -> "Save" }, null)
            .setNegativeButton("Cancel") { _, _ -> d.text = input.text.toString() }
            .create()
        dialog = dlg
        dlg.setOnShowListener {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val t = input.text.toString().trim()
                if (must && t.isEmpty()) { input.error = "Write something first"; return@setOnClickListener }
                if (sending) return@setOnClickListener
                d.text = t; dlg.dismiss()
                val what = when (kind) { "Approved" -> "Approve"; "Accepted" -> "Accept"; "Rejected" -> "Reject"; "New thread" -> "Start a thread"; else -> "Save an answer" } +
                    (i?.id?.let { " · $it" } ?: "") + " · $sheetName"
                authorize(what) { token ->
                sending = true; draw()
                ProjectSheets.send(this, project, i?.id ?: "", kind, t, d.next, d.client, i?.status.orEmpty(), i?.approval.orEmpty(), token) { err ->
                    sending = false
                    if (isFinishing || isDestroyed) return@send
                    if (err == null) {
                        drafts.remove(key)
                        Toast.makeText(this, "Saved in the $sheetName sheet", Toast.LENGTH_LONG).show()
                        if (i == null) finish() else draw()
                    } else {
                        draw()
                        dialog = AlertDialog.Builder(this).setTitle("Not saved").setMessage("$err.\n\nYour words are kept. You can send them again.")
                            .setPositiveButton("Try again") { _, _ -> write(kind, i) }.setNegativeButton("Later", null).show()
                    }
                }
                }
            }
        }
        dlg.show()
    }
}
