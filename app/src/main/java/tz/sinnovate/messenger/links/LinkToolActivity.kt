/*
 * File: LinkToolActivity.kt
 * Purpose: SIN-A20 – the screens of Link tools: shorten any long link under a name you choose, make a page of
 *          links ("link tree") under one name, and share the short link with your own message.
 * What it does: Home lists the names already made and offers "Shorten a link" and "Make a page of links".
 *               Shorten: paste the long link, type the name, write the message ({link} marks where the short
 *               link goes); Save keeps it on the owner's link server, then Share or Copy. Page of links: a name,
 *               a title, and up to 30 rows of label and link. A row of the list can be shared, changed or
 *               deleted. Set up keeps the address of the link server and its secret code (the code is stored
 *               with the other keys, outside backups). Nothing is saved anywhere before Save is pressed.
 *               B14 (SIN-A21): the i button explains every step of every screen; Set up lists its steps and can copy the code.
 *               B15 (SIN-A22): after Save the page says Saved, with Edit, Copy the new link and Share; each link keeps its
 *               own message on this phone; what is being written is kept until it is saved or cleared.
 *               The list the server gave last stays in sight without internet; only Delete takes a link away.
 *               B16 (SIN-A22.01): "Saved links" is a line that opens and closes, on every screen of the tool; with nothing saved it says so.
 * Created: 2026-12-29 (B13)
 */
package tz.sinnovate.messenger

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

class LinkToolActivity : LookActivity() {

    companion object {
        const val TITLE = "Link tools"

        fun open(ctx: Context) {
            val i = Intent(ctx, LinkToolActivity::class.java)
            if (ctx !is android.app.Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private enum class Page { HOME, SHORT, TREE, DONE, SETUP }

    private lateinit var prefs: Prefs
    private var page = Page.HOME
    private var rows: List<LinkServer.Row>? = null
    private var listError = ""
    private var busy = false
    // what is being written; B15: also kept on the phone (prefs.linkDrafts) until it is saved or cleared
    private var name = ""
    private var longLink = ""
    private var message = ""
    private var treeTitle = ""
    private var treeNote = ""
    private val items = ArrayList<Pair<String, String>>()
    private var replacing = false
    private var doneLink = ""
    private var isTree = false
    private var savedOpen = false   // B16 (SIN-A22.01): the line Saved links is open

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        message = prefs.linkMessage
        rows = LinkServer.kept(this)
        // a long link shared to SINNOGRAM from another app arrives here
        intent?.getStringExtra(Intent.EXTRA_TEXT)?.let { t ->
            val found = t.split(Regex("\\s+")).map { LinkRules.cleanUrl(it) }.firstOrNull { it.isNotEmpty() && it.contains("://") }
            if (found != null) { startShort(show = false); longLink = found }
        }
        if (!LinkServer.ready(this)) page = Page.SETUP
        TextScale.bind(this) { if (!isFinishing) draw() }
        draw()
        if (page == Page.HOME) load()
    }

    override fun onPause() {
        keepDraft()
        super.onPause()
    }

    override fun onDestroy() {
        TextScale.removeListener(this)
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        if (page == Page.HOME || (page == Page.SETUP && !LinkServer.ready(this))) finish() else home()
    }

    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun words(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false) =
        ProjectsUi.words(this, s, d, color, bold)
    // B14 (SIN-A21): what the i button says about this part
    private fun <T : android.view.View> T.tip(key: String): T { InfoMode.mark(this, key); return this }
    private fun gap(top: Int = 8) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) }

    private fun home() { keepDraft(); page = Page.HOME; draw(); load() }

    // ---------- B15 (SIN-A22): what is being written stays until it is saved or cleared ----------
    private fun json(s: String) = try { JSONObject(s) } catch (_: Exception) { JSONObject() }
    private fun draftKey() = if (replacing) "edit:$name" else if (isTree) "new-page" else "new-link"

    private fun keepDraft() {
        if (page != Page.SHORT && page != Page.TREE) return
        val all = json(prefs.linkDrafts)
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("label", it.first).put("url", it.second)) }
        all.put(draftKey(), JSONObject().put("name", name).put("long", longLink).put("message", message)
            .put("title", treeTitle).put("note", treeNote).put("items", arr))
        prefs.linkDrafts = all.toString()
    }

    private fun useDraft() {
        val d = json(prefs.linkDrafts).optJSONObject(draftKey()) ?: return
        name = d.optString("name"); longLink = d.optString("long"); message = d.optString("message")
        treeTitle = d.optString("title"); treeNote = d.optString("note")
        items.clear()
        val a = d.optJSONArray("items") ?: JSONArray()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { items.add(it.optString("label") to it.optString("url")) }
    }

    private fun dropDraft(key: String) {
        val all = json(prefs.linkDrafts)
        all.remove(key)
        prefs.linkDrafts = all.toString()
    }

    // each link has its own message; a link made before B15 gets the last message used
    private fun messageOf(n: String) = json(prefs.linkMessages).optString(n).ifBlank { prefs.linkMessage }
    private fun keepMessage(n: String, text: String?) {
        val all = json(prefs.linkMessages)
        if (text.isNullOrBlank()) all.remove(n) else all.put(n, text)
        prefs.linkMessages = all.toString()
    }

    private fun clearForm(c: LinearLayout) {
        if (replacing || busy) return
        c.addView(UiKit.button(this, "Clear and start again", false) {
            AlertDialog.Builder(this).setTitle("Clear what you wrote?")
                .setPositiveButton("Clear") { _, _ ->
                    dropDraft(draftKey())
                    if (isTree) startTree() else startShort()
                }
                .setNegativeButton("Keep", null).show()
        }.tip("lt_clear"))
    }

    private fun draw() {
        when (page) {
            Page.HOME -> drawHome()
            Page.SHORT -> drawShort()
            Page.TREE -> drawTree()
            Page.DONE -> drawDone()
            Page.SETUP -> drawSetup()
        }
    }

    private fun load() {
        if (!LinkServer.ready(this)) return
        LinkServer.list(this) { r, e ->
            rows = r ?: rows
            listError = e
            if (!isFinishing && (page == Page.HOME || savedOpen)) draw()
        }
    }

    // ---------- Home: the two tools and the names already made ----------
    private fun drawHome() {
        val c = UiKit.screen(this, TITLE, onGear = { page = Page.SETUP; draw() }, onBack = { finish() })
        c.addView(words("Give any long link a short name. Whoever presses the short link lands on the long one.", -0.5f, Look.sub))
        c.addView(UiKit.button(this, "Shorten a link", true) { startShort() }.tip("lt_short"))
        c.addView(UiKit.button(this, "Make a page of links", false) { startTree() }.tip("lt_tree"))
        savedLinks(c)
        c.addView(words("A link stays until you delete it yourself. An update or a new installation of SINNOGRAM does not remove it; after a new installation enter the code in Set up and the list comes back.", -1f, Look.sub), gap(12))
        c.addView(UiKit.button(this, "Set up", false) { page = Page.SETUP; draw() }.tip("lt_steps"))
        stamp(c)
    }

    // ---------- B16 (SIN-A22.01): Saved links, a line that opens and closes ----------
    private fun savedLinks(c: LinearLayout) {
        val list = rows
        val count = if (list == null) "" else " (" + list.size + ")"
        c.addView(UiKit.button(this, "Saved links" + count + if (savedOpen) "  ▾" else "  ▸", false) {
            keepDraft(); savedOpen = !savedOpen; draw()
            if (savedOpen && rows == null) load()
        }.apply { contentDescription = "Saved links" + count + if (savedOpen) ", open. Press to close" else ", closed. Press to open" }.tip("lt_list"), gap(16))
        if (!savedOpen) return
        if (listError.isNotEmpty()) c.addView(words(listError, -0.5f, Look.badText))
        if (list == null && listError.isEmpty()) c.addView(words(if (LinkServer.ready(this)) "Reading the list…" else "Empty. Finish Set up first, then save your first link.", -0.5f, Look.sub))
        if (list != null && list.isEmpty()) c.addView(words("Empty. No link is saved yet. Press Shorten a link, then Save, and it stands here.", -0.5f, Look.sub))
        list?.forEach { r ->
            val card = ProjectsUi.panel(this)
            val short = LinkRules.shortLink(LinkRules.cleanBase(prefs.linkBase), r.name)
            card.addView(words(short.substringAfter("://"), 0f, Look.brandText, true))
            card.addView(words(if (r.kind == "tree") "Page: " + r.title + " (" + r.items.size + " links)" else r.url, -1f, Look.sub))
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fun small(label: String, go: () -> Unit, first: Boolean = false) =
                line.addView(UiKit.button(this, label, false) { go() }.apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { if (!first) leftMargin = dp(6) }
                })
            small("Share", { keepDraft(); fill(r); doneLink = short; page = Page.DONE; draw() }, true)
            small("Change", { keepDraft(); change(r) })
            small("Delete", { askDelete(r) })
            card.addView(line)
            c.addView(card, gap(8))
        }
    }

    private fun blank(tree: Boolean) {
        name = ""; longLink = ""; treeTitle = ""; treeNote = ""; items.clear()
        isTree = tree; replacing = false; message = prefs.linkMessage
    }
    private fun startShort(show: Boolean = true) { blank(false); useDraft(); page = Page.SHORT; if (show) draw() }
    private fun startTree() { blank(true); useDraft(); page = Page.TREE; draw() }

    private fun fill(r: LinkServer.Row) {
        blank(r.kind == "tree")
        name = r.name; replacing = true; message = r.message.ifBlank { messageOf(r.name) }
        longLink = r.url; treeTitle = r.title; treeNote = r.note; items.addAll(r.items)
    }

    private fun change(r: LinkServer.Row) { fill(r); useDraft(); page = if (isTree) Page.TREE else Page.SHORT; draw() }

    private fun askDelete(r: LinkServer.Row) {
        AlertDialog.Builder(this)
            .setTitle("Delete this link?")
            .setMessage(LinkRules.shortLink(LinkRules.cleanBase(prefs.linkBase), r.name).substringAfter("://") +
                " will stop working for everybody who has it. This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                LinkServer.delete(this, r.name) { ok, e -> if (ok) { keepMessage(r.name, null); dropDraft("edit:" + r.name) } else toast(e); load() }
            }
            .setNegativeButton("Keep", null)
            .show()
    }

    // ---------- Shorten a link ----------
    private fun drawShort() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { home() }, showGear = false)
        c.addView(words(if (replacing) "Change a short link" else "Shorten a link", 1f, Look.brandText, true))
        savedLinks(c)
        c.addView(words("1. The long link", 0f, bold = true).tip("lt_long"), gap(10))
        val long = UiKit.input(this, "Paste the long link here", longLink, lines = 3)
        long.addTextChangedListener(watch { longLink = it })
        c.addView(long)
        c.addView(UiKit.button(this, "Paste", false) {
            val clip = (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
            val t = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty().trim()
            if (t.isEmpty()) toast("Nothing is copied yet") else long.setText(t)
        })
        c.addView(words("2. The name of the link", 0f, bold = true).tip("lt_name"), gap(10))
        val nm = UiKit.input(this, "For example: kampuni", name)
        nm.isEnabled = !replacing
        c.addView(nm)
        val preview = words(previewOf(LinkRules.cleanName(name)), -0.5f, Look.sub)
        c.addView(preview)
        nm.addTextChangedListener(watch { name = it; preview.text = previewOf(LinkRules.cleanName(it)) })
        val msg = messageBlock(c)
        c.addView(UiKit.button(this, if (busy) "Saving…" else "Save and get the short link", true) {
            if (busy) return@button
            longLink = long.text.toString(); name = LinkRules.cleanName(nm.text.toString()); message = msg.text.toString()
            val url = LinkRules.cleanUrl(longLink)
            if (url.isEmpty()) { toast("Paste a web link first, for example https://…"); return@button }
            if (!LinkRules.nameOk(name)) { toast(LinkRules.say("bad_name")); return@button }
            busy = true; draw()
            LinkServer.saveLink(this, name, url, message, replacing) { ok, e -> saved(ok, e) }
        }.tip("lt_save"))
        clearForm(c)
        stamp(c)
    }

    private fun previewOf(n: String): String {
        val base = LinkRules.cleanBase(prefs.linkBase).substringAfter("://")
        return if (n.isEmpty()) "The short link will be: $base/your-name" else "The short link will be: $base/$n"
    }

    private fun messageBlock(c: LinearLayout): EditText {
        c.addView(words("3. The message that goes with it", 0f, bold = true).tip("lt_message"), gap(10))
        val msg = UiKit.input(this, LinkRules.DEFAULT_MESSAGE, message, lines = 3)
        msg.addTextChangedListener(watch { message = it })
        c.addView(msg)
        c.addView(words("The short link is put where " + LinkRules.MARK + " stands. This link keeps this message; Edit changes it later.", -1f, Look.sub))
        return msg
    }

    private fun saved(ok: Boolean, error: String) {
        busy = false
        // the keyboard would cover the buttons of the next page
        (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).hideSoftInputFromWindow(window.decorView.windowToken, 0)
        if (isFinishing) return
        if (!ok) { toast(error); draw(); return }
        dropDraft(draftKey())
        prefs.linkMessage = message
        keepMessage(name, message)
        replacing = true
        doneLink = LinkRules.shortLink(LinkRules.cleanBase(prefs.linkBase), name)
        page = Page.DONE
        draw()
    }

    // ---------- A page of links ("link tree") ----------
    private fun drawTree() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { home() }, showGear = false)
        c.addView(words(if (replacing) "Change a page of links" else "Make a page of links", 1f, Look.brandText, true))
        savedLinks(c)
        c.addView(words("One short link opens a page that lists several links.", -0.5f, Look.sub))
        c.addView(words("1. The name of the page", 0f, bold = true).tip("lt_name"), gap(10))
        val nm = UiKit.input(this, "For example: huduma", name)
        nm.isEnabled = !replacing
        c.addView(nm)
        val preview = words(previewOf(LinkRules.cleanName(name)), -0.5f, Look.sub)
        c.addView(preview)
        nm.addTextChangedListener(watch { name = it; preview.text = previewOf(LinkRules.cleanName(it)) })
        c.addView(words("2. The title people see", 0f, bold = true).tip("lt_title"), gap(10))
        val ti = UiKit.input(this, "Title of the page", treeTitle)
        ti.addTextChangedListener(watch { treeTitle = it })
        c.addView(ti)
        val no = UiKit.input(this, "A short line under the title (optional)", treeNote)
        no.addTextChangedListener(watch { treeNote = it })
        c.addView(no)
        fun keep() { name = LinkRules.cleanName(nm.text.toString()); treeTitle = ti.text.toString().trim(); treeNote = no.text.toString().trim() }
        c.addView(words("3. The links on the page", 0f, bold = true).tip("lt_items"), gap(10))
        if (items.isEmpty()) c.addView(words("No links yet.", -0.5f, Look.sub))
        items.toList().forEachIndexed { i, it ->
            val card = ProjectsUi.panel(this)
            card.addView(words((i + 1).toString() + ". " + it.first, 0f, bold = true))
            card.addView(words(it.second, -1f, Look.sub))
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            line.addView(UiKit.button(this, "Change", false) { keep(); editItem(i) }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) })
            line.addView(UiKit.button(this, "Remove", false) { keep(); if (i in items.indices) items.removeAt(i); draw() }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) } })
            card.addView(line)
            c.addView(card, gap(8))
        }
        if (items.size < LinkRules.MAX_ITEMS) c.addView(UiKit.button(this, "Add a link", false) { keep(); editItem(-1) })
        val msg = messageBlock(c)
        c.addView(UiKit.button(this, if (busy) "Saving…" else "Save and get the short link", true) {
            if (busy) return@button
            keep(); message = msg.text.toString()
            if (!LinkRules.nameOk(name)) { toast(LinkRules.say("bad_name")); return@button }
            if (treeTitle.isEmpty() || items.isEmpty()) { toast(LinkRules.say("bad_page")); return@button }
            busy = true; draw()
            LinkServer.saveTree(this, name, treeTitle, treeNote, items.toList(), message, replacing) { ok, e -> saved(ok, e) }
        }.tip("lt_save"))
        clearForm(c)
        stamp(c)
    }

    private fun editItem(index: Int) {
        val old = items.getOrNull(index)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val label = EditText(this).apply { hint = "What people read, for example: Registration form"; setText(old?.first ?: "") }
        val link = EditText(this).apply { hint = "The link"; setText(old?.second ?: "") }
        box.addView(label); box.addView(link)
        AlertDialog.Builder(this)
            .setTitle(if (index < 0) "Add a link" else "Change the link")
            .setView(box)
            .setPositiveButton("OK") { _, _ ->
                val u = LinkRules.cleanUrl(link.text.toString())
                if (u.isEmpty()) { toast(LinkRules.say("bad_url")); return@setPositiveButton }
                val row = label.text.toString().trim().ifEmpty { u } to u
                if (index in items.indices) items[index] = row else items.add(row)
                draw()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- Saved: the short link and its message, with Edit, Copy and Share (B15, SIN-A22) ----------
    private fun drawDone() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { home() }, showGear = false)
        c.addView(words("Your short link", 1f, Look.brandText, true))
        val card = ProjectsUi.panel(this)
        card.addView(words(doneLink, 1f, bold = true).apply { setTextIsSelectable(true) })
        c.addView(card, gap(8))
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        line.addView(UiKit.button(this, "✓ Saved", false) { }.apply {
            isEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        line.addView(UiKit.button(this, "Edit", false) { page = if (isTree) Page.TREE else Page.SHORT; draw() }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) }
        }.tip("lt_edit"))
        c.addView(line)
        c.addView(UiKit.button(this, "Copy the new link", true) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Short link", doneLink))
            toast("Copied")
        }.tip("lt_copy"))
        c.addView(UiKit.button(this, "Share", true) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, LinkRules.fill(message, doneLink))
            try { startActivity(Intent.createChooser(send, "Share")) } catch (_: Exception) { toast("No app can share this text") }
        }.tip("lt_share"))
        c.addView(words("What Share sends", 0f, bold = true), gap(12))
        val said = ProjectsUi.panel(this)
        said.addView(words(LinkRules.fill(message, doneLink)).apply { setTextIsSelectable(true) })
        c.addView(said, gap(8))
        c.addView(UiKit.button(this, "See all your links", false) { savedOpen = true; home() })
        stamp(c)
    }

    // ---------- Set up: the address of the link server and its code ----------
    private fun drawSetup() {
        val c = UiKit.screen(this, TITLE, onGear = null, onBack = { if (LinkServer.ready(this)) home() else finish() }, showGear = false)
        c.addView(words("Set up", 1f, Look.brandText, true))
        savedLinks(c)
        c.addView(words("Short links live on your own web address, so that people see a name they trust and you can change or delete a link later. " +
            "This is done once.", -0.5f, Look.sub))
        // B14 (SIN-A21): the steps, in order
        c.addView(words("Steps", 0f, bold = true).tip("lt_steps"), gap(10))
        listOf("1. Make up your own code: at least 16 letters and digits, no spaces. Type it below and press Copy the code.",
            "2. In cPanel open File Manager, then public_html, then the folder of your link address.",
            "3. Copy config.sample.php and name the copy config.php. Open config.php with Edit.",
            "4. Put your code in place of the words in capitals. Keep the quotation marks. Save.",
            "5. Come back here and press Save.").forEach { c.addView(words(it, -0.5f, Look.sub), gap(4)) }
        c.addView(words("The address of your link server", 0f, bold = true).tip("lt_address"), gap(10))
        val base = UiKit.input(this, LinkRules.DEFAULT_BASE, prefs.linkBase)
        c.addView(base)
        c.addView(words("The code of the link server", 0f, bold = true).tip("lt_code"), gap(10))
        val code = UiKit.input(this, if (prefs.linkCode.isNotEmpty()) "A code is saved. Paste a new one to change it" else "Paste the code", "", secret = true)
        c.addView(code)
        // B14 (SIN-A21): the same code goes into config.php, so it can be copied from here
        c.addView(UiKit.button(this, "Copy the code", false) {
            val k = code.text.toString().trim()
            if (k.length < 16) { toast(if (k.isEmpty()) "Type the code first" else "The code has at least 16 characters"); return@button }
            val clip = ClipData.newPlainText("Code", k)
            // the phone does not show the code in its copy preview
            clip.description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
            toast("Copied. Paste it in config.php")
        }.tip("lt_copy_code"))
        c.addView(words("The code is kept on this phone only, with the other keys, and is not part of a backup.", -1f, Look.sub))
        c.addView(UiKit.button(this, "Save", true) {
            val b = LinkRules.cleanBase(base.text.toString())
            if (b.isEmpty()) { toast("Type the address, starting with https://"); return@button }
            val k = code.text.toString().trim()
            if (k.isNotEmpty() && k.length < 16) { toast("The code has at least 16 characters"); return@button }
            prefs.linkBase = b
            if (k.isNotEmpty()) prefs.linkCode = k
            if (!LinkServer.ready(this)) { toast("Paste the code too"); draw(); return@button }
            rows = null; listError = ""
            home()
        })
        stamp(c)
    }

    private fun watch(on: (String) -> Unit) = object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: android.text.Editable?) { on(s?.toString().orEmpty()) }
    }

    private fun stamp(c: LinearLayout) {
        c.addView(TextView(this).apply {
            text = "SINNOGRAM " + AppVersion.installedLabel(this@LinkToolActivity) + " · SIN-A20"
            setTextColor(Look.sub)
            textSize = 11f
            setPadding(0, dp(16), 0, 0)
        })
    }
}
