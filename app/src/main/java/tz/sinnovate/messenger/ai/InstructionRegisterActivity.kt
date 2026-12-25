/*
 * File: InstructionRegisterActivity.kt
 * Purpose: LRN-01.12 and LRN-05 (SIN-CR-20261216-001, A087) – Settings → AI jobs → "Instruction register".
 * What it does: Shows the sync state with the Google Sheet register (link set up?, last sync, result), a Sync now
 *               button, the register link override (for builds without the GitHub secret), every instruction with
 *               its permanent ID, source, status and version, and the latest supervision report (duplicates,
 *               conflicts, outdated rules, recurring mistakes and Claude's recommendations). A recommendation can be
 *               copied or sent to the sheet as a DRAFT rule; nothing is ever activated automatically.
 * Created: 2026-12-16 (A087)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class InstructionRegisterActivity : LookActivity() {

    companion object {
        fun open(ctx: Context) {
            val i = Intent(ctx, InstructionRegisterActivity::class.java)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    @Volatile private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        InstructionRegister.migrateIfNeeded(this)
        TextScale.bind(this) { if (!isFinishing) try { build() } catch (_: Exception) { } }
        build()
    }

    override fun onResume() { super.onResume(); build() }

    private fun muted(s: String) = UiKit.label(this, s, 0.85f, false, UiKit.MUTED)

    // [IRA_P001] Run a background job, then rebuild the screen
    private fun background(start: String, job: () -> String) {
        if (busy) return
        busy = true
        Toast.makeText(this, start, Toast.LENGTH_SHORT).show()
        Thread {
            val r = try { job() } catch (e: Exception) { "Failed: " + AutoReplyLog.scrub(e.message ?: "error") }
            runOnUiThread { busy = false; if (!isFinishing) { Toast.makeText(this, r, Toast.LENGTH_LONG).show(); build() } }
        }.start()
    }

    // [IRA_P002] The screen
    private fun build() {
        val c = UiKit.screen(this, "Instruction register", onGear = null, onBack = { finish() }, showGear = false)

        // sync state
        val sync = UiKit.card(this, "Google Sheet register", "📒")
        InfoMode.mark(sync, "ir_intro")
        sync.addView(muted("Every instruction for the AI has a permanent ID (INS-0001 …) and is kept in the Google Sheet " +
            "\"SINNOGRAM — LRN-01 — AI Instruction Register\", so it survives app updates and reinstalls. Only APPROVED rules " +
            "are used by the AI; drafts are never active until you approve them in the sheet."))
        if (InstructionRegister.configured(this)) {
            sync.addView(UiKit.label(this, "✓ Register link set up", 0.9f, true, UiKit.GREEN_DARK))
        } else {
            sync.addView(UiKit.label(this, "⚠ Not set up yet: add the register web-app link and secret below (or as GitHub secrets).", 0.9f, true, UiKit.RED))
        }
        sync.addView(muted("Last sync: " + InstructionRegister.lastSync(this).ifBlank { "never" } + " – " + InstructionRegister.lastResult(this)))
        val now = UiKit.button(this, "Sync now") { background("Syncing with the sheet…") { InstructionRegister.sync(applicationContext) } }
        InfoMode.mark(now, "ir_sync")
        sync.addView(now)
        val link = UiKit.input(this, "Register web-app link (https://script.google.com/…/exec)",
            getSharedPreferences("sinno_instruction_register", MODE_PRIVATE).getString("url", "") ?: "")
        val secret = UiKit.input(this, "Register secret code", "")
        sync.addView(link); sync.addView(secret)
        val save = UiKit.button(this, "Save link", primary = false) {
            val u = link.text.toString().trim()
            if (u.isNotEmpty() && !u.startsWith("https://")) { Toast.makeText(this, "The link must start with https://", Toast.LENGTH_LONG).show(); return@button }
            val t = secret.text.toString().trim().ifEmpty { InstructionRegister.token(this) }
            InstructionRegister.setLink(this, u, t)
            Toast.makeText(this, if (u.isEmpty()) "Using the link built into the app" else "Link saved", Toast.LENGTH_SHORT).show()
            build()
        }
        InfoMode.mark(save, "ir_link")
        sync.addView(save)
        c.addView(sync)

        // supervision
        val sup = UiKit.card(this, "Claude supervision of the instructions", "🧭")
        InfoMode.mark(sup, "is_intro")
        sup.addView(muted("Checks the approved rules for duplicates, conflicts, outdated dates or fees and mistakes that keep " +
            "coming back (Reply review, last 14 days), then Claude reviews the whole register and recommends improvements. " +
            "Runs once a day; nothing is changed without you."))
        val run = UiKit.button(this, "Run supervision now") {
            background("Supervising the instructions…") {
                val r = InstructionSupervisor.run(applicationContext)
                "${r.findings.size} finding(s) – ${r.note}"
            }
        }
        InfoMode.mark(run, "is_run")
        sup.addView(run)
        val rep = InstructionSupervisor.latest(this)
        if (rep == null) sup.addView(muted("Not run yet."))
        else {
            sup.addView(UiKit.label(this, "Run ${rep.runId} · ${rep.time.take(16).replace('T', ' ')} · ${rep.findings.size} finding(s)", 0.9f, true))
            sup.addView(muted(rep.note))
            if (rep.findings.isEmpty()) sup.addView(UiKit.label(this, "✓ No problems found", 0.9f, true, UiKit.GREEN_DARK))
            rep.findings.forEach { f ->
                val col = when (f.severity) { "high" -> UiKit.RED; "medium" -> UiKit.INK; else -> UiKit.MUTED }
                sup.addView(UiKit.label(this, "${f.id} · ${f.type.replace('_', ' ')} · ${f.severity}" +
                    (if (f.instructions.isEmpty()) "" else " · " + f.instructions.joinToString(", ")), 0.85f, true, col))
                sup.addView(UiKit.label(this, f.finding, 0.9f))
                if (f.recommendation.isNotBlank()) {
                    sup.addView(muted("Recommendation: " + f.recommendation + " (" + f.reviewer + ")"))
                    sup.addView(UiKit.button(this, "Copy recommendation", primary = false) {
                        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("recommendation", f.recommendation))
                        Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
                    })
                    if (f.type == "gap" || f.type == "recurring_mistake" && f.instructions.isEmpty()) {
                        sup.addView(UiKit.button(this, "Send to the sheet as a draft rule", primary = false) {
                            val id = InstructionRegister.addDraft(this, f.recommendation, "from ${f.id}")
                            Toast.makeText(this, "Draft $id – approve it in the sheet to use it", Toast.LENGTH_LONG).show()
                            build()
                        })
                    }
                }
            }
        }
        c.addView(sup)

        // the rules
        val rules = InstructionRegister.load(this).sortedBy { it.id }
        val list = UiKit.card(this, "Instructions (" + rules.count { it.status == InstructionRegister.ST_APPROVED } + " approved, " +
            rules.count { it.status == InstructionRegister.ST_DRAFT } + " draft, " + rules.count { it.status == InstructionRegister.ST_RETIRED } + " retired)", "📋")
        InfoMode.mark(list, "ir_list")
        if (rules.isEmpty()) list.addView(muted("No instructions yet."))
        rules.forEach { r ->
            val col = when (r.status) { InstructionRegister.ST_APPROVED -> UiKit.GREEN_DARK; InstructionRegister.ST_DRAFT -> UiKit.INK; else -> UiKit.MUTED }
            list.addView(UiKit.label(this, "${r.id} · ${r.status} · v${r.version} · ${r.source}" +
                (if (r.scope != InstructionRegister.SCOPE_ALL) " · ${r.scope}" else "") + (if (r.evidence.isNotBlank()) " · 📎 screenshot" else ""), 0.8f, true, col))
            list.addView(UiKit.label(this, r.text, 0.9f))
        }
        c.addView(list)
    }
}
