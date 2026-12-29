/*
 * File: GroupReadActivity.kt
 * Purpose: IN-186 / IN-188 – the WhatsApp group info screens: consent, read or type, review, share.
 * What it does: Every visit starts with an explicit consent screen (what will be read, that the list
 *               stays on the phone until Share, that SINNOGRAM uploads nothing). After agree it opens
 *               WhatsApp so the user can pick a group. While Group info is open and Accessibility is
 *               on, it reads the group name and member rows. Manual fallback is always on the same
 *               flow: type the group name, add members from contacts or by typing name + number.
 *               The user can edit or remove entries, then "Send to SVT" (B12) opens SVT's page
 *               "Add a WhatsApp group" with the list filled in, or Share uses the Android share sheet.
 *               Collected data lives in memory only for this visit.
 *               B16 (SIN-A19.01): while WhatsApp is open a bar over it leads the person (GroupReadBar); its button "Check
 *               the list" comes back here on the list. New: Copy the list, and Send to the questionnaire.
 * Created: 2026-12-29 (IN-186, IN-188)
 */
package tz.sinnovate.messenger

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class GroupReadActivity : LookActivity() {

    companion object {
        const val TITLE = "WhatsApp group info"
        const val EXTRA_DEMO = "demo"
        private const val EXTRA_REVIEW = "review"
        private const val REQ_CONTACTS = 1861
        private const val REQ_PICK = 1862

        // B16: from the bar over WhatsApp, back to the list that was read
        fun review(ctx: android.content.Context) {
            val i = Intent(ctx, GroupReadActivity::class.java).putExtra(EXTRA_REVIEW, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }

        fun open(ctx: android.content.Context) {
            val i = Intent(ctx, GroupReadActivity::class.java)
            if (ctx !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private enum class Page { CONSENT, COLLECT, REVIEW }

    private var page = Page.CONSENT
    private var pendingPick = false
    private var demo = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        demo = if (BuildConfig.DEBUG) intent?.getStringExtra(EXTRA_DEMO).orEmpty() else ""
        val back = intent?.getBooleanExtra(EXTRA_REVIEW, false) == true && GroupReadSession.consented
        if (savedInstanceState == null && !back) GroupReadSession.beginVisit()
        if (back) page = if (GroupReadSession.members.isEmpty()) Page.COLLECT else Page.REVIEW
        if (demo == "review") loadDemoReview()
        else if (demo == "consent") page = Page.CONSENT
        else if (savedInstanceState != null) {
            page = try { Page.valueOf(savedInstanceState.getString("page") ?: "CONSENT") } catch (_: Exception) { Page.CONSENT }
        }
        TextScale.bind(this) { if (!isFinishing) draw() }
        draw()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("page", page.name)
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        if (i.getBooleanExtra(EXTRA_REVIEW, false) && GroupReadSession.consented) {
            page = if (GroupReadSession.members.isEmpty()) Page.COLLECT else Page.REVIEW
            draw()
        }
    }

    override fun onResume() {
        super.onResume()
        GroupReadBar.hide()
        if (page == Page.COLLECT && GroupReadSession.consented) {
            val n = GroupReadSession.members.size
            GroupReadSession.status = if (n == 0) "No members read yet." else "Read $n member(s) of ${GroupReadSession.groupName.ifBlank { "the group" }}. Press Review list."
        }
        if (page != Page.CONSENT) draw()
    }

    override fun onDestroy() {
        TextScale.removeListener(this)
        if (isFinishing) GroupReadSession.clear()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        when (page) {
            Page.REVIEW -> { page = Page.COLLECT; draw() }
            Page.COLLECT -> { GroupReadSession.clear(); finish() }
            Page.CONSENT -> finish()
        }
    }

    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun words(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false) =
        ProjectsUi.words(this, s, d, color, bold)

    private fun draw() {
        when (page) {
            Page.CONSENT -> consent()
            Page.COLLECT -> collect()
            Page.REVIEW -> review()
        }
    }

    private fun consent() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { finish() }, showGear = false)
        c.addView(words(TITLE, 2f, Look.brandText, true))
        c.addView(words("Please read this every time you use WhatsApp group info.", -0.5f, Look.sub),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8); bottomMargin = dp(10) })
        val card = ProjectsUi.panel(this)
        card.addView(words("What will be read", 0f, bold = true))
        card.addView(words("The WhatsApp group name, and each member's name and WhatsApp number, from the group's Group info screen while that screen is open. If WhatsApp shows a saved contact name instead of a number, SINNOGRAM may look up that name in this phone's contacts.", -0.5f, Look.sub))
        card.addView(words("Where it stays", 0f, bold = true).apply { setPadding(0, dp(10), 0, 0) })
        card.addView(words("The list stays on this phone until you choose Send, Copy or Share. SINNOGRAM does not upload it, does not keep it after you leave this tool, and does not send it to any server.", -0.5f, Look.sub))
        card.addView(words("Nothing is uploaded by SINNOGRAM.", 0f, Look.brandText, true).apply { setPadding(0, dp(8), 0, 0) })
        c.addView(card)
        c.addView(UiKit.button(this, "I agree", true) {
            GroupReadSession.agree()
            page = Page.COLLECT
            askContactsIfNeeded()
            draw()
        })
        c.addView(UiKit.button(this, "Cancel", false) { finish() })
        stamp(c)
    }

    private fun collect() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { GroupReadSession.clear(); finish() }, showGear = false)
        c.addView(words("1. Press Open WhatsApp and open the group.\n2. A bar of SINNOGRAM at the bottom of WhatsApp shows the name of the group you chose. Press ✓ to read it, or ✕ if it is the wrong one. Nothing is read before ✓.\n3. It counts the people while it reads: the group's name, and the names and numbers.\n4. Press Check the list. You come back here.", -0.5f, Look.sub))
        c.addView(UiKit.button(this, "Open WhatsApp", true) { openWhatsApp(WaListenerService.WA) })
        c.addView(UiKit.button(this, "Open WhatsApp Business", false) { openWhatsApp(WaListenerService.WAB) })
        if (WaAccessibilityService.instance == null) {
            c.addView(words("Accessibility is off, so the group cannot be read from the screen. You can still type the group and members below.", -0.5f, Look.badText))
            c.addView(UiKit.button(this, "Turn on Accessibility", false) {
                try { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (_: Exception) { }
            })
        }
        val status = words(GroupReadSession.status.ifBlank { "No members read yet." }, -0.5f, Look.sub)
        c.addView(status)
        manualBlock(c)
        c.addView(UiKit.button(this, "Review list", true) {
            if (GroupReadSession.groupName.isBlank()) toast("Type the group name, or read it from WhatsApp")
            page = Page.REVIEW
            draw()
        })
        stamp(c)
    }

    private fun review() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { page = Page.COLLECT; draw() }, showGear = false)
        c.addView(words("Check the list. Edit or remove anyone before you share.", -0.5f, Look.sub))
        val nameBox = UiKit.input(this, "Group name", GroupReadSession.groupName)
        nameBox.setOnFocusChangeListener { _, has -> if (!has) GroupReadSession.groupName = nameBox.text.toString().trim() }
        c.addView(nameBox)
        if (GroupReadSession.members.isEmpty()) {
            c.addView(words("No members yet. Add them from contacts or by typing.", -0.5f, Look.sub))
        }
        GroupReadSession.members.toList().forEachIndexed { i, m ->
            val row = ProjectsUi.panel(this)
            val line = m.name + GroupShareFormat.SEP + m.number
            row.addView(words(line, 0f, bold = true))
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(UiKit.button(this, "Edit", false) { editMember(i) }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            actions.addView(UiKit.button(this, "Remove", false) {
                if (i in GroupReadSession.members.indices) GroupReadSession.members.removeAt(i)
                draw()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(8) }
            })
            row.addView(actions)
            c.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        }
        manualBlock(c)
        // B12: one press hands the checked list to SVT's page "Add a WhatsApp group"
        c.addView(UiKit.button(this, "Send to SVT", true) {
            GroupReadSession.groupName = nameBox.text.toString().trim().ifBlank { GroupReadSession.groupName }
            sendToSvt()
        })
        c.addView(words("SVT opens with the group name and the people filled in. Nothing is saved there until you press Save.", -0.5f, Look.sub))
        // B16: the questionnaire of company registration, and a plain copy
        c.addView(UiKit.button(this, "Send to the questionnaire", true) {
            GroupReadSession.groupName = nameBox.text.toString().trim().ifBlank { GroupReadSession.groupName }
            sendTo(SvtLink::questionnaire)
        })
        c.addView(words("The questionnaire opens with these people in its list. You choose the project there and press Add.", -0.5f, Look.sub))
        c.addView(UiKit.button(this, "Copy the list", false) {
            GroupReadSession.groupName = nameBox.text.toString().trim().ifBlank { GroupReadSession.groupName }
            (getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Group",
                GroupShareFormat.text(GroupReadSession.groupName, GroupReadSession.members.toList())))
            toast("Copied: ${GroupReadSession.members.size} people")
        })
        c.addView(UiKit.button(this, "Share another way", false) {
            GroupReadSession.groupName = nameBox.text.toString().trim().ifBlank { GroupReadSession.groupName }
            shareNow()
        })
        stamp(c)
    }

    private fun manualBlock(c: LinearLayout) {
        c.addView(words("If reading fails, type the group and add members here.", -0.5f, Look.sub).apply { setPadding(0, dp(12), 0, 0) })
        val g = UiKit.input(this, "Group name", GroupReadSession.groupName)
        g.setOnFocusChangeListener { _, has -> if (!has) GroupReadSession.groupName = g.text.toString().trim() }
        c.addView(g)
        c.addView(UiKit.button(this, "Add from phone contacts", false) { pickContact() })
        c.addView(UiKit.button(this, "Type name and number", false) { editMember(-1) })
    }

    private fun stamp(c: LinearLayout) {
        c.addView(TextView(this).apply {
            text = "SINNOGRAM " + AppVersion.installedLabel(this@GroupReadActivity) + " · IN-186"
            setTextColor(Look.sub)
            textSize = 11f
            setPadding(0, dp(16), 0, 0)
        })
    }

    private fun openWhatsApp(pkg: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            toast(if (pkg == WaListenerService.WAB) "WhatsApp Business is not installed" else "WhatsApp is not installed")
            return
        }
        GroupReadSession.resumeReading()
        try { startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {
            toast("Could not open WhatsApp")
        }
    }

    private fun askContactsIfNeeded() {
        if (GroupContacts.granted(this)) return
        try { requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS) } catch (_: Exception) { }
    }

    private fun pickContact() {
        if (!GroupContacts.granted(this)) {
            pendingPick = true
            askContactsIfNeeded()
            return
        }
        try {
            startActivityForResult(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI), REQ_PICK)
        } catch (_: Exception) { toast("Could not open contacts") }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_PICK || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            contentResolver.query(uri, arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ), null, null, null)?.use { cur ->
                if (cur.moveToFirst()) {
                    val name = cur.getString(0)?.trim().orEmpty().ifBlank { "Unknown" }
                    val number = GroupShareFormat.normalizeNumber(cur.getString(1) ?: "")
                    GroupReadSession.putMember(GroupShareFormat.Member(name, number))
                    page = Page.REVIEW
                    draw()
                }
            }
        } catch (_: Exception) { toast("Could not read that contact") }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_CONTACTS) return
        val ok = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        if (!ok) toast("Contacts not allowed. You can still type a name and number.")
        if (pendingPick && ok) { pendingPick = false; pickContact() }
        else pendingPick = false
    }

    private fun editMember(index: Int) {
        val existing = GroupReadSession.members.getOrNull(index)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val name = EditText(this).apply { hint = "Name"; setText(existing?.name ?: "") }
        val number = EditText(this).apply { hint = "WhatsApp number"; setText(existing?.number ?: "") }
        box.addView(name); box.addView(number)
        AlertDialog.Builder(this)
            .setTitle(if (index < 0) "Add a member" else "Edit member")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val n = name.text.toString().trim()
                if (n.isEmpty()) { toast("Type a name"); return@setPositiveButton }
                val num = GroupShareFormat.normalizeNumber(number.text.toString())
                val row = GroupShareFormat.Member(n, num)
                if (index in GroupReadSession.members.indices) GroupReadSession.members[index] = row
                else GroupReadSession.putMember(row)
                page = Page.REVIEW
                draw()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareNow() {
        val group = GroupReadSession.groupName.trim()
        if (group.isEmpty()) { toast("Type the group name first"); return }
        val text = GroupShareFormat.text(group, GroupReadSession.members.toList())
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        try { startActivity(Intent.createChooser(send, "Share")) } catch (_: Exception) { toast("No app can share this text") }
    }

    // B12: opens SVT (the installed SVT app, or the browser) on "Add a WhatsApp group" with this list.
    // The list travels after the # sign of the address, which stays on the phone.
    private fun sendToSvt() = sendTo(SvtLink::address)

    private fun sendTo(where: (String, List<GroupShareFormat.Member>) -> String) {
        val group = GroupReadSession.groupName.trim()
        if (group.isEmpty()) { toast("Type the group name first"); return }
        if (GroupReadSession.members.isEmpty()) { toast("Add at least one member first"); return }
        val address = where(group, GroupReadSession.members.toList())
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) { toast("Could not open it. Use Copy the list.") }
    }

    private fun loadDemoReview() {
        GroupReadSession.agree()
        GroupReadSession.groupName = "Test Group Arusha"
        GroupReadSession.members.clear()
        GroupReadSession.putMember(GroupShareFormat.Member("Amina Test", "+255700000001"))
        GroupReadSession.putMember(GroupShareFormat.Member("Juma Sample", "+255700000002"))
        GroupReadSession.putMember(GroupShareFormat.Member("Neema Demo", ""))
        page = Page.REVIEW
    }
}
