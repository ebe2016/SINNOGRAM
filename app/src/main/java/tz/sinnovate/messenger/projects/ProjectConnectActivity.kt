/*
 * File: ProjectConnectActivity.kt
 * Purpose: SIN-A08.01 – connects this phone to the project sheets with one pasted connection code.
 * What it does: Checks the code's form, keeps it encrypted, tries it at once and says plainly whether the sheets were read.
 *               The code is never shown again after it is saved. Disconnect removes it from the phone.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-25 (B05): a saved code shows as dots, with Connected and Disconnect beside it (Ismail, 25 Dec 2026).
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.LinearLayout

class ProjectConnectActivity : LookActivity() {
    companion object {
        fun open(ctx: Context) = ctx.startActivity(Intent(ctx, ProjectConnectActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private var col: LinearLayout? = null
    private var note = ""
    private val redraw: () -> Unit = { if (!isFinishing) draw() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)   // the code can read private project records
        Look.sync(this)
        col = UiKit.screen(this, "Project sheets", onGear = null, onBack = { finish() }, showGear = false)
        ProjectSheets.watch(redraw)
        draw()
    }

    override fun onDestroy() { ProjectSheets.unwatch(redraw); super.onDestroy() }

    private fun draw() {
        val c = col ?: return
        c.removeAllViews()
        val on = ProjectSheets.connected(this)
        val p = UiKit.card(this, if (on) "Connected" else "Not connected yet")
        p.addView(UiKit.label(this, ProjectsUi.readLine(this), 1f, true, if (ProjectSheets.error.isEmpty()) UiKit.INK else UiKit.RED))
        if (ProjectSheets.error.isNotEmpty()) p.addView(UiKit.label(this, ProjectSheets.error, 0.9f, false, UiKit.RED))
        ProjectSheets.board?.let { b ->
            b.projects.filter { !it.ok }.forEach { p.addView(UiKit.label(this, "${it.code}: ${it.error}", 0.9f, false, UiKit.RED)) }
        }
        if (on) {
            p.addView(UiKit.label(this, "Connection code", 0.9f, false, UiKit.MUTED))
            p.addView(UiKit.label(this, "•".repeat(24), 1.1f, true).apply { contentDescription = "A connection code is saved. It is hidden." })
        }
        if (on) p.addView(UiKit.button(this, if (ProjectSheets.loading) "Reading…" else "Read the sheets now") { ProjectSheets.refresh(this) })
        if (on) p.addView(UiKit.button(this, "Disconnect", primary = false) {
            AlertDialog.Builder(this).setTitle("Disconnect the project sheets?").setMessage("The sheets themselves are not changed. You need the code to connect again.")
                .setPositiveButton("Disconnect") { _, _ -> ProjectSheets.disconnect(this) }.setNegativeButton("Cancel", null).show()
        })
        c.addView(p)
        val q = UiKit.card(this, if (on) "Paste another code" else "Paste the connection code")
        q.addView(UiKit.label(this, "It comes from your own Google Apps Script. It is kept encrypted on this phone and is not in any backup. Do not share it: it can read your project sheets. Writing requires a verified Google owner session; only a tick on your own assignment does not.", 0.9f, false, UiKit.MUTED))
        val input = UiKit.input(this, "Connection code", "", secret = true)
        q.addView(input)
        if (note.isNotEmpty()) q.addView(UiKit.label(this, note, 0.9f, true, UiKit.RED))
        q.addView(UiKit.button(this, "Connect") {
            if (ProjectSheets.connect(this, input.text.toString())) { note = ""; ProjectSheets.refresh(this) }
            else { note = "This is not a full connection code. It starts with https://script.google.com and has a # in it."; draw() }
        })
        c.addView(q)
    }
}
