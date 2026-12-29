/*
 * File: AiKeyMenu.kt
 * Purpose: SIN-A25 (B17) – the state line and the three dots on each AI provider card (asked by Ismail, 29 Dec 2026, 18:59 to 19:00).
 * What it does: stateRow() shows the state in plain words with the time of the last check, and ⋮ beside it: State now (one very short
 *               question to the AI), Usage, Edit the key, Copy the key, Disconnect. Edit and Copy open only after the phone's own lock
 *               (fingerprint, PIN or pattern); on a phone without a lock SINNOGRAM's PIN is asked; with neither it says that one is needed.
 *               The window with the key cannot be photographed (FLAG_SECURE), the copied key is marked sensitive and leaves the clipboard
 *               after one minute, and the key is never written in a message, a log or a backup.
 * Created: 2026-12-29 (B17)
 */
package tz.sinnovate.messenger

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PersistableBundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast

object AiKeyMenu {

    private const val CLIP_MS = 60_000L

    fun color(s: AiUsage.State): Int = when (s) {
        AiUsage.State.OK -> UiKit.GREEN
        AiUsage.State.KEY, AiUsage.State.CREDIT, AiUsage.State.OTHER -> UiKit.RED
        else -> UiKit.MUTED
    }

    fun line(act: SettingsActivity, prefs: Prefs, p: String): Pair<String, Int> {
        if (ProviderConnect.status[p] == "checking") return "Checking the key…" to UiKit.MUTED
        val (s, at) = AiUsage.state(act, prefs, p)
        val sign = if (s == AiUsage.State.OK) "✓ " else if (color(s) == UiKit.RED) "✖ " else "○ "
        val whenTxt = when {
            s == AiUsage.State.NONE || s == AiUsage.State.UNTESTED -> ""
            at > 0 -> "\nLast check: " + SleepSchedule.dateTime(at, prefs)
            else -> "\nLast check: before this version"
        }
        val key = prefs.apiKey(p)
        return (sign + AiUsage.words(s) + (if (key.isBlank()) "" else "\nKey: " + ProviderConnect.mask(key)) + whenTxt) to color(s)
    }

    fun stateRow(act: SettingsActivity, prefs: Prefs, p: String, redraw: () -> Unit): View {
        val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val (text, col) = line(act, prefs, p)
        row.addView(UiKit.label(act, text, 0.95f, true, col), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val dots = ImageButton(act).apply {
            setImageResource(R.drawable.ic_more)
            setColorFilter(Look.brandText)
            setBackgroundColor(0)
            contentDescription = "More for " + AiClient.label(p) + ": state, usage, edit, copy, disconnect"
            setOnClickListener { if (!InfoMode.on) menu(act, this, prefs, p, redraw) }
        }
        InfoMode.mark(dots, "ai_key_menu")
        row.addView(dots, LinearLayout.LayoutParams(UiKit.dp(act, 48), UiKit.dp(act, 48)))
        return row
    }

    fun items(hasKey: Boolean): List<String> =
        if (hasKey) listOf("State now", "Usage", "Edit the key", "Copy the key", "Disconnect") else listOf("Usage", "Connect API")

    private fun menu(act: SettingsActivity, anchor: View, prefs: Prefs, p: String, redraw: () -> Unit) {
        val pm = PopupMenu(act, anchor)
        items(prefs.apiKey(p).isNotBlank()).forEach { pm.menu.add(it) }
        pm.setOnMenuItemClickListener { mi ->
            when (mi.title.toString()) {
                "State now" -> stateNow(act, prefs, p, redraw)
                "Usage" -> usage(act, prefs, p)
                "Edit the key" -> unlock(act, "Show the ${AiClient.label(p)} key") { edit(act, prefs, p, redraw) }
                "Copy the key" -> unlock(act, "Copy the ${AiClient.label(p)} key") { copy(act, prefs, p) }
                "Connect API" -> { ProviderConnect.begin(act, p); redraw() }
                "Disconnect" -> disconnect(act, p, redraw)
            }
            true
        }
        pm.show()
    }

    // One very short question, because only a real answer shows that there is still credit
    private fun stateNow(act: SettingsActivity, prefs: Prefs, p: String, redraw: () -> Unit) {
        val label = AiClient.label(p)
        ProviderConnect.status[p] = "checking"
        redraw()
        Thread {
            try { AiClient.ask(prefs, p, "Answer with one word.", listOf(AiClient.Msg("user", "Ready?"))) } catch (_: Exception) { }
            act.runOnUiThread {
                ProviderConnect.status.remove(p)
                if (act.isFinishing || act.isDestroyed) return@runOnUiThread
                redraw()
                AlertDialog.Builder(act).setTitle(label).setMessage(line(act, prefs, p).first).setPositiveButton("OK", null).show()
            }
        }.start()
    }

    fun usageWords(s: AiUsage.Sum, prefs: Prefs): String =
        "Counted by SINNOGRAM on this phone" + (if (s.since.isBlank()) "" else " since " + s.since) + ":\n\n" +
            "Today: ${s.today} calls\nLast ${AiUsage.KEEP_DAYS} days: ${s.month} calls, ${s.failed} of them failed\n" +
            "Last use: " + (if (s.last == 0L) "not yet" else SleepSchedule.dateTime(s.last, prefs)) +
            "\n\nThe money you spent and the credit that is left stand with the provider only. Open its page to see them."

    private fun usage(act: SettingsActivity, prefs: Prefs, p: String) {
        AlertDialog.Builder(act).setTitle("Usage: " + AiClient.label(p)).setMessage(usageWords(AiUsage.sum(act, p), prefs))
            .setPositiveButton("Open the provider's page") { _, _ ->
                try { act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AiUsage.usageUrl(p)))) }
                catch (_: Exception) { Toast.makeText(act, "No browser found", Toast.LENGTH_LONG).show() }
            }.setNegativeButton("Close", null).show()
    }

    // ---------------- the lock before the key is shown or copied ----------------

    fun unlock(act: SettingsActivity, what: String, go: () -> Unit) {
        val prefs = Prefs(act)
        if (OwnerCheck.secure(act)) {
            OwnerCheck.confirm(act, what) { ok, error -> if (ok) go() else Toast.makeText(act, error ?: "Not confirmed", Toast.LENGTH_LONG).show() }
            return
        }
        if (!Profile.hasPin(prefs)) {
            AlertDialog.Builder(act).setTitle("A lock is needed first")
                .setMessage("The key is shown only to you. Set a screen lock on this phone, or a PIN in SINNOGRAM (Settings, Profile & security), then try again.")
                .setPositiveButton("OK", null).show()
            return
        }
        val pin = EditText(act).apply { hint = "SINNOGRAM PIN"; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        AlertDialog.Builder(act).setTitle(what).setMessage("Enter your SINNOGRAM PIN.").setView(padded(act, pin))
            .setPositiveButton("Continue") { _, _ ->
                val wait = Profile.lockoutSeconds(prefs)
                if (wait > 0) Toast.makeText(act, "Too many wrong tries. Wait $wait s.", Toast.LENGTH_LONG).show()
                else if (Profile.checkPin(prefs, pin.text.toString())) go()
                else Toast.makeText(act, "Wrong PIN", Toast.LENGTH_LONG).show()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun padded(act: SettingsActivity, v: View) = LinearLayout(act).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(UiKit.dp(act, 20), UiKit.dp(act, 8), UiKit.dp(act, 20), 0)
        addView(v)
    }

    private fun edit(act: SettingsActivity, prefs: Prefs, p: String, redraw: () -> Unit) {
        if (act.isFinishing || act.isDestroyed) return
        val box = EditText(act).apply {
            setText(prefs.apiKey(p))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            isSaveEnabled = false
        }
        val d = AlertDialog.Builder(act).setTitle("Edit the key: " + AiClient.label(p))
            .setMessage("The new key is tested first. If the provider refuses it, the key you have now stays.")
            .setView(padded(act, box))
            .setPositiveButton("Test and save") { _, _ ->
                val k = box.text.toString().trim()
                if (k.isEmpty()) Toast.makeText(act, "The box is empty. To take the key away use Disconnect.", Toast.LENGTH_LONG).show()
                else { ProviderConnect.connect(act, p, k) { _, msg -> Toast.makeText(act, msg, Toast.LENGTH_LONG).show(); if (!act.isFinishing && !act.isDestroyed) redraw() }; redraw() }
            }.setNegativeButton("Cancel", null).create()
        d.window?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        d.show()
    }

    private fun copy(act: SettingsActivity, prefs: Prefs, p: String) {
        val key = prefs.apiKey(p)
        if (key.isBlank()) return
        val clip = ClipData.newPlainText("Key", key)
        clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        (act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        Toast.makeText(act, "Copied. It leaves the clipboard after one minute.", Toast.LENGTH_LONG).show()
        val app = act.applicationContext
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ ProviderConnect.clearClipboardIf(app, key) }, CLIP_MS)
    }

    fun disconnect(act: SettingsActivity, p: String, redraw: () -> Unit) {
        AlertDialog.Builder(act)
            .setTitle("Disconnect ${AiClient.label(p)}?")
            .setMessage("The saved key is removed from this phone. You can connect again any time.")
            .setPositiveButton("Disconnect") { _, _ -> ProviderConnect.disconnect(act, p); redraw() }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
