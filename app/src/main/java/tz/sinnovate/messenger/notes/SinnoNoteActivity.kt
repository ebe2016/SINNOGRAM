/*
 * File: SinnoNoteActivity.kt
 * Purpose: SIN-A18 – the screens of SINNONOTE, as approved by Ismail on 28 Dec 2026 (docs/design/SINNONOTE_ver002.html).
 * What it does: Front page (write a note, search, notes without a project, notebooks), a notebook with its sections, a note, writing
 *               (type, speak, handwrite, photo, checklist, tidy up), and sending: the project, who should do it, fingerprint or PIN, then
 *               a new thread in the Minutes of that project's sheet (SIN-A13). The answer is read from the same thread.
 *               What is written is kept on this phone when the screen is left. Nothing is sent without Send and the fingerprint.
 * Created: 2026-12-28 (B11)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class SinnoNoteActivity : LookActivity() {

    companion object {
        private const val M = ViewGroup.LayoutParams.MATCH_PARENT
        private const val W = ViewGroup.LayoutParams.WRAP_CONTENT
        private const val REQ_CAMERA = 9411
        private const val REQ_PICK = 9412
        private const val SIDE = 1400
        private const val EXTRA_WRITE = "write"

        fun open(ctx: Context, write: Boolean = false) {
            val i = Intent(ctx, SinnoNoteActivity::class.java).putExtra(EXTRA_WRITE, write)
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { ctx.startActivity(i) } catch (_: Exception) { }
        }
    }

    private enum class Page { HOME, BOOK, NOTE, WRITE, FIND }

    private lateinit var prefs: Prefs
    private var page = Page.HOME
    private var before = Page.HOME
    private var book = ""
    private var section = ""
    private var cur: NoteRules.Note? = null
    private var input: EditText? = null
    private var words = ""
    private var sending = false
    private var scroll: ScrollView? = null
    private var drawn = ""
    private var dialog: AlertDialog? = null
    private val redraw: () -> Unit = {
        SinnoNote.follow(this, ProjectSheets.board)
        if (!isFinishing && !isDestroyed && page != Page.WRITE && page != Page.FIND) build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        ProjectSheets.watch(redraw)
        if (savedInstanceState != null) {
            page = try { Page.valueOf(savedInstanceState.getString("page").orEmpty()) } catch (_: Exception) { Page.HOME }
            book = savedInstanceState.getString("book").orEmpty(); section = savedInstanceState.getString("section").orEmpty()
            cur = SinnoNote.one(this, savedInstanceState.getLong("note"))
            if (cur == null && (page == Page.NOTE || page == Page.WRITE)) page = Page.HOME
        } else if (intent.getBooleanExtra(EXTRA_WRITE, false)) write(SinnoNote.fresh(this))
        ProjectSheets.refreshIfOld(this)
        SinnoNote.follow(this, ProjectSheets.board)
        build()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra(EXTRA_WRITE, false) == true) { keep(); write(SinnoNote.fresh(this)) }
        build()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("page", page.name); out.putString("book", book); out.putString("section", section); out.putLong("note", cur?.id ?: 0L)
    }

    override fun onPause() { keep(); super.onPause() }
    override fun onDestroy() { ProjectSheets.unwatch(redraw); dialog?.dismiss(); super.onDestroy() }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (InfoMode.consumeBack()) return; back() }

    private fun back() {
        when (page) {
            Page.HOME -> { finish(); return }
            Page.WRITE -> { keep(); val c = cur; page = if (c != null && SinnoNote.one(this, c.id) != null) Page.NOTE else before }
            Page.NOTE -> page = before
            else -> page = Page.HOME
        }
        input = null
        build()
    }

    // ---------- small parts ----------
    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun say(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    private fun text(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false) = ProjectsUi.words(this, s, d, color, bold)
    private fun put(c: LinearLayout, v: View, bottom: Int = 12) = c.addView(v, ProjectsUi.wide(0, dp(bottom)))
    private fun head(c: LinearLayout, s: String) = c.addView(ProjectsUi.words(this, s, 0.5f, Look.ink, heading = true), ProjectsUi.wide(dp(6), dp(8)))
    private fun small(c: LinearLayout, s: String) = c.addView(text(s, -1f, Look.sub), ProjectsUi.wide(0, dp(12)))
    private fun code(key: String) = ProjectBoard.codeOf(key)

    private fun chip(label: String, on: Boolean, go: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; minHeight = dp(46); typeface = if (on) Look.bold else Look.regular
        setTextSize(TypedValue.COMPLEX_UNIT_SP, UiKit.textSize(this@SinnoNoteActivity) - 1f)
        setTextColor(if (on) 0xFFFFFFFF.toInt() else Look.ink)
        background = Look.box(this@SinnoNoteActivity, if (on) Look.fill else Look.card, 23, if (on) Look.fill else Look.edge)
        setPadding(dp(15), dp(8), dp(15), dp(8)); isSelected = on; isFocusable = true
        contentDescription = label + if (on) ", chosen" else ""
        setOnClickListener { if (!InfoMode.on) go() }
    }

    private fun chips(c: LinearLayout, v: List<View>, bottom: Int = 12) = put(c, Flow(this, dp(8)).apply { v.forEach { addView(it) } }, bottom)

    private fun tile(key: String): View = when {
        key.isBlank() -> TextView(this).apply {
            text = "?"; gravity = Gravity.CENTER; typeface = Look.heading; setTextColor(Look.warnText)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f); background = Look.box(this@SinnoNoteActivity, Look.warnBg, 13, Look.warnEdge)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        key.startsWith(NoteRules.OWN) -> ImageView(this).apply {
            setImageResource(R.drawable.ic_nl_note); setColorFilter(Look.brandText); background = Look.box(this@SinnoNoteActivity, Look.tint, 13)
            setPadding(dp(10), dp(10), dp(10), dp(10)); layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        else -> ProjectsUi.codeTile(this, code(key))
    }

    private fun line(left: View, title: String, sub: String, tag: NoteRules.State?, go: () -> Unit): View {
        val r = ProjectsUi.rowOf(this).apply { setPadding(0, dp(10), 0, dp(10)); minimumHeight = dp(64); isFocusable = true; isClickable = true }
        r.addView(left)
        val w = ProjectsUi.column(this)
        w.addView(ProjectsUi.words(this, title, 0f, bold = true, lines = 2)); w.addView(ProjectsUi.words(this, sub, -1.5f, Look.sub, lines = 2))
        r.addView(w, LinearLayout.LayoutParams(0, W, 1f).apply { leftMargin = dp(12); rightMargin = dp(8) })
        if (tag != null && tag != NoteRules.State.HERE) r.addView(stateTag(tag)) else r.addView(ProjectsUi.icon(this, R.drawable.ic_nl_chevron, Look.sub, 20))
        r.contentDescription = "$title. $sub" + if (tag != null && tag != NoteRules.State.HERE) ". ${tag.label}" else ""
        r.setOnClickListener { if (!InfoMode.on) go() }
        return r
    }

    private fun stateTag(s: NoteRules.State) = text(s.label, -2.5f, when (s) { NoteRules.State.ANSWERED -> Look.warnText; NoteRules.State.FINISHED -> Look.okText; else -> Look.brandText }, true).apply {
        setPadding(dp(9), dp(4), dp(9), dp(4))
        background = Look.box(this@SinnoNoteActivity, when (s) { NoteRules.State.ANSWERED -> Look.warnBg; NoteRules.State.FINISHED -> Look.okBg; else -> Look.tint }, 9)
    }

    private fun list(c: LinearLayout, notes: List<NoteRules.Note>) {
        val p = ProjectsUi.panel(this, 14, 4)
        notes.forEachIndexed { k, n ->
            if (k > 0) p.addView(ProjectsUi.hair(this))
            val sub = (if (n.book.isBlank()) "No project yet" else SinnoNote.bookName(this, n.book) + ", " + n.section) + if (n.who.isBlank()) "" else " · " + if (n.who == ProjectBoard.OWNER) "Me" else n.who
            p.addView(line(tile(n.book), NoteRules.title(n), sub, SinnoNote.state(n)) { cur = n; before = page; page = Page.NOTE; build() })
        }
        put(c, p)
    }

    private fun ask(title: String, hint: String, max: Int, done: (String) -> Unit) {
        val e = EditText(this).apply { this.hint = hint; filters = arrayOf(InputFilter.LengthFilter(max)); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES; setSingleLine() }
        val box = ProjectsUi.column(this).apply { setPadding(dp(22), dp(10), dp(22), 0); addView(e, ProjectsUi.wide()) }
        dialog = AlertDialog.Builder(this).setTitle(title).setView(box).setPositiveButton("Add") { _, _ -> if (e.text.isNotBlank()) done(e.text.toString().trim()) }.setNegativeButton("Cancel", null).show()
    }

    // ---------- the pages ----------
    private fun build() {
        val n = cur
        val name = when (page) { Page.HOME -> "SINNONOTE"; Page.BOOK -> SinnoNote.bookName(this, book); Page.NOTE -> "Note"; Page.WRITE -> if (n != null && SinnoNote.one(this, n.id) != null) "Change the note" else "New note"; Page.FIND -> "Search notes" }
        val same = "$page $book $section ${n?.id}"; val y = if (same == drawn) scroll?.scrollY ?: 0 else 0
        val c = UiKit.screen(this, name, onGear = null, onBack = { back() }, showGear = false)
        if (SinnoNote.broken.isNotEmpty()) put(c, ProjectsUi.panel(this).apply { addView(text(SinnoNote.broken, 0f, Look.badText)) })
        when (page) {
            Page.HOME -> home(c)
            Page.BOOK -> notebook(c)
            Page.NOTE -> if (n == null) { page = Page.HOME; home(c) } else one(c, SinnoNote.one(this, n.id) ?: n)
            Page.WRITE -> if (n == null) { page = Page.HOME; home(c) } else writing(c, n)
            Page.FIND -> search(c)
        }
        // a choice on the page does not throw him back to the top
        var up = c.parent
        while (up != null && up !is ScrollView) up = up.parent
        scroll = up as? ScrollView; drawn = same
        if (y > 0) scroll?.post { scroll?.scrollTo(0, y) }
    }

    // [P001] Front page
    private fun home(c: LinearLayout) {
        val all = SinnoNote.all(this)
        put(c, ProjectsUi.action(this, "Write a note") { before = Page.HOME; write(SinnoNote.fresh(this)); build(); type() }.apply { minHeight = dp(60) })
        put(c, ProjectsUi.action(this, "Search all notes", 1) { page = Page.FIND; words = ""; build() })
        val loose = all.filter { it.book.isBlank() }
        if (loose.isNotEmpty()) { head(c, "Needs a project"); list(c, loose) }
        head(c, "Notebooks")
        val p = ProjectsUi.panel(this, 14, 4)
        SinnoNote.books(this).forEachIndexed { k, (key, title) ->
            if (k > 0) p.addView(ProjectsUi.hair(this))
            val mine = all.filter { it.book == key }
            val back = mine.count { SinnoNote.state(it) == NoteRules.State.ANSWERED }
            p.addView(line(tile(key), title, (if (mine.size == 1) "1 page" else "${mine.size} pages") + if (back > 0) ", $back answered" else "", null) { book = key; section = ""; page = Page.BOOK; build() })
        }
        put(c, p)
        put(c, ProjectsUi.action(this, "Add a notebook", 1) { ask("New notebook", "Name", 40) { SinnoNote.addBook(this, it); build() } })
        small(c, "Every project is a notebook by itself. Notes stay on this phone until you send them; they are in the SINNOGRAM full backup.")
    }

    // [P002] One notebook and its sections
    private fun notebook(c: LinearLayout) {
        chips(c, listOf(chip("All", section.isEmpty()) { section = ""; build() }) + SinnoNote.sections(this).map { s -> chip(s, section == s) { section = s; build() } } +
            chip("+ Section", false) { ask("New section", "Name", 40) { SinnoNote.addSection(this, it); section = it; build() } })
        val mine = SinnoNote.all(this).filter { it.book == book && (section.isEmpty() || it.section == section) }
        if (mine.isEmpty()) put(c, ProjectsUi.panel(this).apply { addView(text("No page here yet", 0f, bold = true)); addView(text("Write one, and it stays in this section.", -1f, Look.sub)) })
        else list(c, mine)
        put(c, ProjectsUi.action(this, "New page") { before = Page.BOOK; write(SinnoNote.fresh(this, book, section.ifEmpty { NoteRules.SECTIONS[0] })); build(); type() })
    }

    // [P003] Search
    private fun search(c: LinearLayout) {
        val found = ProjectsUi.column(this)
        fun show() {
            found.removeAllViews()
            if (words.isBlank()) { small(found, "Any word, project, section or person."); return }
            val r = NoteRules.find(SinnoNote.all(this), words) { SinnoNote.bookName(this, it) }
            if (r.isEmpty()) small(found, "Nothing found.") else list(found, r)
        }
        c.addView(UiKit.searchBox(this, "Any word, project or person", words) { words = it; show() }, ProjectsUi.wide(0, dp(12)))
        c.addView(found)
        show()
    }

    // [P004] One note: its words, pictures, and where it stands
    private fun one(c: LinearLayout, n: NoteRules.Note) {
        cur = n
        val s = SinnoNote.state(n)
        val p = ProjectsUi.panel(this)
        var first = true
        n.text.split("\n").forEachIndexed { k, l ->
            if (l.isBlank()) return@forEachIndexed
            val t = if (first) ProjectsUi.words(this, l, 2f, heading = true) else text(l)
            if (NoteRules.isBox(l)) {
                t.minHeight = dp(46); t.gravity = Gravity.CENTER_VERTICAL; t.isFocusable = true
                t.setOnClickListener { val m = n.copy(text = NoteRules.tick(n.text, k)); if (SinnoNote.put(this, m)) build() else say("Could not be kept. Is the phone full?") }
            } else t.setTextIsSelectable(true)
            p.addView(t, ProjectsUi.wide(0, dp(6))); first = false
        }
        pictures(p, n, false)
        p.addView(text(SleepSchedule.dateTime(n.changed, prefs) + ", " + SinnoNote.bookName(this, n.book) + if (n.book.isBlank()) "" else ", ${n.section}", -1.5f, Look.sub), ProjectsUi.wide(dp(4)))
        put(c, p)

        if (n.sent) {
            val q = ProjectsUi.panel(this)
            val r = ProjectsUi.rowOf(this)
            r.addView(ProjectsUi.words(this, n.who, 1f, heading = true), LinearLayout.LayoutParams(0, W, 1f)); r.addView(stateTag(s)); q.addView(r)
            q.addView(text("${n.thread}, sent ${SleepSchedule.dateTime(n.sentAt, prefs)}", -1.5f, Look.sub), ProjectsUi.wide(0, dp(8)))
            val item = SinnoNote.item(n)
            val answers = item?.minutes?.filter { !it.from.trim().equals(ProjectBoard.OWNER, true) } ?: emptyList()
            answers.takeLast(3).forEach { m -> q.addView(ProjectsUi.hair(this)); q.addView(text("${m.from}, ${m.at}", -1.5f, Look.sub), ProjectsUi.wide(dp(8))); q.addView(text(m.text).apply { setTextIsSelectable(true) }, ProjectsUi.wide(0, dp(8))) }
            if (answers.isEmpty()) q.addView(text("It is in the ${SinnoNote.bookName(this, n.book)} sheet. ${if (n.who in NoteRules.AIS) "${n.who} sees it when it next reads that sheet." else "Tell ${n.who} yourself: use Share."} The answer comes here.", 0f, Look.sub))
            put(c, q)
            if (item != null) put(c, ProjectsUi.action(this, "Open the thread and answer") { ProjectThreadActivity.open(this, n.book, n.thread) })
            else put(c, ProjectsUi.action(this, if (ProjectSheets.loading) "Reading the sheet…" else "Read the sheets again", 1) { ProjectSheets.refresh(this) })
            put(c, ProjectsUi.action(this, if (n.done) "Open it again" else "Finished", 1) { SinnoNote.put(this, n.copy(done = !n.done)); build() })
        } else {
            if (n.canSend && n.who != ProjectBoard.OWNER) put(c, ProjectsUi.action(this, if (sending) "Sending…" else "Send to ${n.who}") { send(n) })
            put(c, ProjectsUi.action(this, if (n.book.isBlank()) "Choose a project" else if (n.canSend || n.own) "Change" else "Change, or say who does it", if (n.canSend) 1 else 0) { write(n); build() })
            put(c, ProjectsUi.action(this, if (n.done) "Open it again" else "Finished", 1) { SinnoNote.put(this, n.copy(done = !n.done)); build() })
        }
        val r = LinearLayout(this)
        r.addView(ProjectsUi.action(this, "Share", 2) { share(n) }, LinearLayout.LayoutParams(0, M, 1f))
        r.addView(ProjectsUi.action(this, "Delete", 2) { delete(n) }, LinearLayout.LayoutParams(0, M, 1f).apply { leftMargin = dp(10) })
        put(c, r)
    }

    private fun pictures(p: LinearLayout, n: NoteRules.Note, change: Boolean) = n.pics.forEach { name ->
        val b = SinnoNote.bitmap(this, name, 1000)
        if (b == null) { p.addView(text("A picture is no longer on this phone.", -1f, Look.sub)); return@forEach }
        p.addView(ImageView(this).apply { setImageBitmap(b); adjustViewBounds = true; contentDescription = "Picture in the note" }, ProjectsUi.wide(dp(4), dp(8)))
        if (change) p.addView(ProjectsUi.action(this, "Take this picture out", 2) { cur?.let { c -> typed(); cur = cur?.copy(pics = c.pics - name); build() } }, ProjectsUi.wide(0, dp(8)))
    }

    private fun share(n: NoteRules.Note) {
        try { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, n.text.trim().ifBlank { NoteRules.title(n) }), "Share the note")) }
        catch (_: Exception) { say("No app was found to share with.") }
    }

    private fun delete(n: NoteRules.Note) {
        dialog = AlertDialog.Builder(this).setTitle("Delete this note?")
            .setMessage("\"${NoteRules.title(n)}\" is removed from this phone and cannot be brought back." + if (n.sent) " What was sent stays in the project sheet." else "")
            .setPositiveButton("Delete") { _, _ -> if (SinnoNote.remove(this, n.id)) { cur = null; page = if (before == Page.NOTE) Page.HOME else before; build() } else say("Could not be deleted") }
            .setNegativeButton("Cancel", null).show()
    }

    // [P005] Writing
    private fun write(n: NoteRules.Note) { cur = n; page = Page.WRITE; input = null }
    private fun typed() { val e = input ?: return; cur = cur?.copy(text = e.text.toString()) }
    private fun type() { input?.let { e -> e.requestFocus(); e.postDelayed({ (getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager).showSoftInput(e, 0) }, 200) } }

    // Kept when the screen is left, when another screen opens over it, and before sending
    private fun keep(): Boolean {
        if (page != Page.WRITE) return true
        typed()
        val n = cur ?: return true
        if (n.empty) return false
        val ok = SinnoNote.put(this, n)
        if (!ok) say(SinnoNote.broken.ifBlank { "The note could not be kept. Is the phone full?" })
        return ok
    }

    private fun writing(c: LinearLayout, n: NoteRules.Note) {
        val e = EditText(this).apply {
            hint = "Write quickly. The first line is the title."
            setText(n.text); setSelection(n.text.length); minLines = 5; gravity = Gravity.TOP
            setTextSize(TypedValue.COMPLEX_UNIT_SP, UiKit.textSize(this@SinnoNoteActivity)); setTextColor(Look.ink); setHintTextColor(Look.sub)
            background = Look.box(this@SinnoNoteActivity, Look.card, 16, Look.sub); setPadding(dp(14), dp(12), dp(14), dp(12))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            filters = arrayOf(InputFilter.LengthFilter(NoteRules.MAX_NOTE))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) { cur = cur?.copy(text = s?.toString().orEmpty()) }
            })
        }
        input = e
        put(c, e)
        val t = ProjectsUi.panel(this, 14, 8)
        if (n.pics.isNotEmpty()) { pictures(t, n, true); put(c, t) }
        chips(c, listOf(
            chip("Speak", false) { IdeaInput.start(this, IdeaInput.MODE_VOICE) { add(it) } },
            chip("Handwrite", false) { pad() },
            chip("Photo", false) { photo() },
            chip("Checklist", false) { val (s, at) = NoteRules.addBox(e.text.toString(), maxOf(0, e.selectionStart)); e.setText(s); e.setSelection(minOf(at, s.length)); type() },
            chip("Tidy up", false) { tidy() }))

        head(c, "Which project?")
        chips(c, SinnoNote.books(this).map { (key, name) -> chip(if (key.startsWith(NoteRules.OWN)) name else "${code(key)} · $name", n.book == key) { typed(); cur = cur?.copy(book = key, who = if (key.startsWith(NoteRules.OWN)) "" else cur?.who.orEmpty()); build() } })
        head(c, "Section")
        chips(c, SinnoNote.sections(this).map { s -> chip(s, n.section == s) { typed(); cur = cur?.copy(section = s); build() } })
        if (n.book.isNotBlank() && !n.own) {
            head(c, "Who should do it?")
            chips(c, SinnoNote.people(this).map { w -> chip(w, n.who == w) { typed(); cur = cur?.copy(who = if (cur?.who == w) "" else w); build() } } +
                chip("Me", n.who == ProjectBoard.OWNER) { typed(); cur = cur?.copy(who = if (cur?.who == ProjectBoard.OWNER) "" else ProjectBoard.OWNER); build() } +
                chip("+ Developer", false) { ask("Add a person", "Name of the developer", 40) { typed(); SinnoNote.addPerson(this, it); cur = cur?.copy(who = it); build() } })
        }
        if (n.book.isNotBlank() && !n.own && n.who.isNotBlank() && n.who != ProjectBoard.OWNER)
            put(c, ProjectsUi.action(this, if (sending) "Sending…" else "Send to ${n.who}") { typed(); if (cur?.empty != false) say("Write something first") else if (keep()) cur?.let { send(SinnoNote.one(this, it.id) ?: it) } })
        put(c, ProjectsUi.action(this, "Keep on this phone", if (n.who.isBlank() || n.who == ProjectBoard.OWNER) 0 else 1) {
            typed()
            if (cur?.empty != false) say("Write something first")
            else if (keep()) { page = Page.NOTE; input = null; say("Kept on this phone"); build() }
        })
    }

    // Words that come back from speaking, scanning or handwriting go to the end of the note
    private fun add(s: String?) {
        if (s.isNullOrBlank() || isFinishing || isDestroyed) return
        typed()
        val n = cur ?: return
        val old = n.text.trimEnd()
        cur = n.copy(text = if (old.isEmpty()) s else if (old.endsWith("☐")) "$old $s" else "$old\n$s")
        if (page == Page.WRITE) { input = null; build() }
        SinnoNote.put(this, cur ?: return)
    }

    // [P006] Handwriting: kept as a picture, or read into words by the connected AI
    private fun pad() {
        val pad = FeatureRequestActivity.InkPad(this)
        pad.layoutParams = LinearLayout.LayoutParams(M, (resources.displayMetrics.heightPixels * 0.45f).toInt())
        val box = ProjectsUi.column(this).apply { setPadding(dp(14), dp(6), dp(14), 0); addView(text("Write with your finger.", -1f, Look.sub)); addView(pad) }
        val d = AlertDialog.Builder(this).setTitle("Handwriting").setView(box).setPositiveButton("Keep as a picture", null).setNeutralButton("Clear", null).setNegativeButton("Read into words", null).create()
        dialog = d
        d.setOnShowListener {
            d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener { pad.clear() }
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { val b = pad.toBase64(); if (b == null) say("Write something first") else { d.dismiss(); picture(b) } }
            d.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener { val b = pad.toBase64(); if (b == null) say("Write something first") else { d.dismiss(); read(b) } }
        }
        d.show()
    }

    private fun read(b64: String) {
        say("Reading the words…")
        val app = applicationContext
        Thread {
            val s = IdeaInput.readPicture(Prefs(app), b64)
            runOnUiThread { if (s == null) { say("The words could not be read. The writing is kept as a picture."); picture(b64) } else add(s) }
        }.start()
    }

    private fun picture(b64: String) {
        typed()
        val n = cur ?: return
        val name = SinnoNote.keepPic(this, n.id, b64)
        if (name == null) { say("The picture could not be kept. Is the phone full?"); return }
        val m = n.copy(pics = n.pics + name)
        cur = m; SinnoNote.put(this, m)
        if (!isFinishing && !isDestroyed) { input = null; build() }
    }

    // [P007] Photo: taken now, from the phone, or only its words
    private fun shot() = File(File(cacheDir, "share").apply { mkdirs() }, "note_photo.jpg")
    private fun photo() {
        dialog = AlertDialog.Builder(this).setTitle("Photo").setItems(arrayOf("Take a photo", "Choose a picture", "Scan a page into words")) { _, k ->
            try {
                when (k) {
                    0 -> {
                        val f = shot(); if (f.exists()) f.delete()
                        @Suppress("DEPRECATION")
                        startActivityForResult(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                            .putExtra(android.provider.MediaStore.EXTRA_OUTPUT, androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f))
                            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION), REQ_CAMERA)
                    }
                    1 -> @Suppress("DEPRECATION") startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), REQ_PICK)
                    else -> IdeaInput.start(this, IdeaInput.MODE_SCAN) { add(it) }
                }
            } catch (_: Exception) { say("No app was found for this.") }
        }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (OwnerCheck.onResult(requestCode, resultCode)) return
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || (requestCode != REQ_CAMERA && requestCode != REQ_PICK)) return
        val uri = data?.data
        Thread {
            val b = try {
                val raw = if (requestCode == REQ_CAMERA) shot().readBytes() else uri?.let { u -> contentResolver.openInputStream(u)?.use { it.readBytes() } }
                raw?.let { ImageUtil.toBase64Jpeg(it, SIDE) }
            } catch (_: Throwable) { null }
            try { if (requestCode == REQ_CAMERA) shot().delete() } catch (_: Exception) { }
            runOnUiThread { if (b == null) say("That picture could not be used.") else picture(b) }
        }.start()
    }

    // [P008] Tidy up: the connected AI puts the words in order; he chooses
    private fun tidy() {
        typed()
        val n = cur ?: return
        if (n.text.isBlank()) { say("Write something first"); return }
        if (n.text.length > AiPolish.MAX_INPUT) { say("This note is too long to tidy up in one go."); return }
        say("Tidying up…")
        val app = applicationContext
        Thread {
            val r = try { AiClient.askWithFallback(Prefs(app), NoteRules.tidySystem(), listOf(AiClient.Msg("user", n.text))).second.trim() } catch (_: Exception) { "" }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (r.isBlank()) { say("The AI did not answer. Is it connected in Settings?"); return@runOnUiThread }
                dialog = AlertDialog.Builder(this).setTitle("Is this what you mean?")
                    .setView(ScrollView(this).apply { addView(text(r).apply { setPadding(dp(22), dp(10), dp(22), 0) }) })
                    .setPositiveButton("Use this") { _, _ -> if (cur?.id == n.id) { cur = cur?.copy(text = r); input = null; if (page == Page.WRITE) build(); cur?.let { SinnoNote.put(this, it) } } }
                    .setNegativeButton("Keep mine", null).show()
            }
        }.start()
    }

    // [P009] Send: says what goes and where, then the fingerprint or PIN, then the sheet
    private fun send(n: NoteRules.Note) {
        if (sending) return
        if (n.empty || n.sent) return
        val over = NoteRules.tooLong(n)
        if (over > 0) { say("Too long for the sheet by $over letters. Make it shorter, or send it in two notes."); return }
        val where = SinnoNote.bookName(this, n.book)
        if (!ProjectSheets.connected(this)) {
            dialog = AlertDialog.Builder(this).setTitle("The project sheets are not connected").setMessage("The note is kept on this phone. Connect the sheets once, then send it.")
                .setPositiveButton("Connect") { _, _ -> ProjectConnectActivity.open(this) }.setNeutralButton("Share instead") { _, _ -> share(n) }.setNegativeButton("Later", null).show(); return
        }
        if (!ProjectSheets.canWrite) {
            if (ProjectSheets.board == null) { ProjectSheets.refresh(this); say("Reading the sheets first. Try again in a moment. The note is kept."); return }
            if (ProjectSheets.signInClient.isNotBlank() && ProjectSheets.atomic) {
                OwnerSignIn.get(this, ProjectSheets.signInClient, false) { token, err ->
                    if (isFinishing || isDestroyed) return@get
                    if (token == null) { say(err ?: "Google sign-in did not work"); return@get }
                    ProjectSheets.useToken(this, token); ProjectSheets.refresh(this)
                    say("Signed in. Checking with the sheet; then press Send again.")
                }
                return
            }
            dialog = AlertDialog.Builder(this).setTitle("Sending is not set up yet")
                .setMessage("The sheets can only be read from this phone now. The one-time setup of Google sign-in is in docs/SIGN_IN_SETUP.md (SIN-A13). The note is kept; you can share it meanwhile.")
                .setPositiveButton("Share") { _, _ -> share(n) }.setNegativeButton("Later", null).show(); return
        }
        dialog = AlertDialog.Builder(this).setTitle("Send to ${n.who}?")
            .setMessage("${NoteRules.title(n)}\n\nProject: $where\nSection: ${n.section}\nGoes to: Minutes of the $where sheet" + (if (n.pics.isEmpty()) "" else "\n\nPictures are not sent. They stay on this phone.") +
                "\n\n" + if (n.who in NoteRules.AIS) "${n.who} sees it when it next reads that sheet." else "Tell ${n.who} yourself: Share sends the words by WhatsApp.")
            .setPositiveButton("Send") { _, _ -> confirmed(n, where) }.setNegativeButton("Not yet", null).show()
    }

    private fun confirmed(n: NoteRules.Note, where: String) {
        if (sending) return
        sending = true
        fun stop(why: String?) { sending = false; if (!isFinishing && !isDestroyed) { if (why != null) say("Not sent. $why. The note is kept."); if (page != Page.WRITE) build() } }
        OwnerCheck.confirm(this, "Send a note to ${n.who} · $where") { ok, err ->
            if (!ok) { stop(err ?: "Not confirmed"); return@confirm }
            fun go(token: String) = ProjectSheets.startThread(this, n.book, NoteRules.message(n), n.who, NoteRules.clientId(n), token) { thread, e ->
                if (thread != null) {
                    val m = (SinnoNote.one(this, n.id) ?: n).copy(thread = thread, sentAt = System.currentTimeMillis())
                    SinnoNote.put(this, m); cur = m
                    if (!isFinishing && !isDestroyed) { page = Page.NOTE; input = null; say("Sent to ${n.who}, $thread") }
                    stop(null)
                } else stop(e)
            }
            if (ProjectSheets.signInClient.isBlank()) { go(""); return@confirm }
            OwnerSignIn.fresh(this, ProjectSheets.signInClient) { token, e -> if (token == null) stop(e ?: "Google sign-in did not work") else { ProjectSheets.useToken(this, token); go(token) } }
        }
    }

    // Puts chips in a row and goes on to the next line when it is full
    private class Flow(ctx: Context, private val gap: Int) : ViewGroup(ctx) {
        private fun place(width: Int, put: Boolean): Int {
            var x = 0; var y = 0; var h = 0
            for (k in 0 until childCount) {
                val v = getChildAt(k)
                if (x > 0 && x + v.measuredWidth > width) { x = 0; y += h + gap; h = 0 }
                if (put) v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight)
                x += v.measuredWidth + gap; h = maxOf(h, v.measuredHeight)
            }
            return y + h
        }
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = MeasureSpec.getSize(widthMeasureSpec)
            for (k in 0 until childCount) getChildAt(k).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            setMeasuredDimension(w, place(w, false))
        }
        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) { place(r - l, true) }
    }
}
