/*
 * File: ProjectsUi.kt
 * Purpose: SIN-A08.02 / .03 / .04 – draws the Projects list, one project, the Bell and the "needs you" card on Home.
 * What it does: Draws into the app shell (FloatingBubble) from what ProjectSheets read last. Always says when the sheets were
 *               read and marks a sheet that could not be read. Nothing is made up: before the sheets are connected it
 *               says so and offers Connect. A tap on a thread opens ProjectThreadActivity.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-25 (B05): Refresh stands at the top of every list, and the Bell shows his own assignments with a tick (SIN-A08.07).
 * Changed: 2026-12-25 (B04): Progress comes first in a project that has a checklist (SIN-A08.06).
 */
package tz.sinnovate.messenger

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

object ProjectsUi {
    private const val M = ViewGroup.LayoutParams.MATCH_PARENT
    private const val W = ViewGroup.LayoutParams.WRAP_CONTENT

    // What is open now (kept while the app runs)
    var openProject: String? = null
    private var tab = "Minutes"
    private var filter = "All"
    private const val TASKS = "Your assignments"

    private fun dp(c: Context, v: Int) = UiKit.dp(c, v)
    private fun sp(c: Context, d: Float) = UiKit.textSize(c) + d

    fun words(c: Context, s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false, heading: Boolean = false, lines: Int = 0) =
        TextView(c).apply {
            text = s
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, d))
            typeface = if (heading) Look.heading else if (bold) Look.bold else Look.regular
            if (lines > 0) { maxLines = lines; ellipsize = TextUtils.TruncateAt.END }
            if (heading && android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
        }

    fun column(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
    fun rowOf(c: Context) = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    fun wide(top: Int = 0, bottom: Int = 0) = LinearLayout.LayoutParams(M, W).apply { topMargin = top; bottomMargin = bottom }
    private fun rest() = LinearLayout.LayoutParams(0, W, 1f)

    fun panel(c: Context, padH: Int = 16, padV: Int = 14) = column(c).apply {
        background = Look.box(c, Look.card, 18)
        elevation = dp(c, 2).toFloat()
        setPadding(dp(c, padH), dp(c, padV), dp(c, padH), dp(c, padV))
    }

    fun icon(c: Context, res: Int, color: Int, size: Int = 24) = ImageView(c).apply {
        setImageResource(res); setColorFilter(color)
        layoutParams = LinearLayout.LayoutParams(dp(c, size), dp(c, size))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun codeTile(c: Context, code: String): View = TextView(c).apply {
        text = code; gravity = Gravity.CENTER; typeface = Look.heading
        setTextColor(0xFFFFFFFF.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (code.length > 3) 11.5f else 13f)
        background = Look.box(c, Look.project(code), 13)
        layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44))
    }

    private fun iconTile(c: Context, res: Int, fill: Int): View = FrameLayout(c).apply {
        background = Look.box(c, fill, 13)
        addView(icon(c, res, 0xFFFFFFFF.toInt()), FrameLayout.LayoutParams(dp(c, 24), dp(c, 24), Gravity.CENTER))
        layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44))
    }

    // kind: 0 = blue with white words, 1 = gentle blue, 2 = grey
    fun action(c: Context, label: String, kind: Int = 0, onTap: () -> Unit) = TextView(c).apply {
        text = label; gravity = Gravity.CENTER; typeface = Look.bold
        minHeight = dp(c, 48)
        setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, 0f))
        setTextColor(when (kind) { 0 -> 0xFFFFFFFF.toInt(); 1 -> Look.brandText; else -> Look.ink })
        background = Look.box(c, when (kind) { 0 -> Look.fill; 1 -> Look.tint; else -> Look.neutral }, 12)
        isFocusable = true
        setOnClickListener { if (!InfoMode.on) onTap() }
    }

    private fun tap(v: View, say: String, onTap: () -> Unit) {
        v.isClickable = true; v.isFocusable = true; v.contentDescription = say
        v.setOnClickListener { if (!InfoMode.on) onTap() }
    }

    fun needChip(c: Context, n: ProjectBoard.Need) = TextView(c).apply {
        text = n.label; typeface = Look.bold
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, -2.5f))
        setPadding(dp(c, 11), dp(c, 4), dp(c, 11), dp(c, 4))
        val (bg, fg) = when (n) {
            ProjectBoard.Need.APPROVE -> Look.fill to 0xFFFFFFFF.toInt()
            ProjectBoard.Need.DECIDE -> Look.tint to Look.brandText
            ProjectBoard.Need.ACCEPT -> Look.okBg to Look.okText
            else -> Look.fillBad to 0xFFFFFFFF.toInt()
        }
        setTextColor(fg); background = Look.box(c, bg, 13)
    }

    // Set by the shell: folds the floating panel away before one of our own screens opens under it
    var leaving: () -> Unit = {}

    fun openThread(c: Context, i: ProjectBoard.Item) { leaving(); ProjectThreadActivity.open(c, i.project, i.id) }
    private fun connect(c: Context) { leaving(); ProjectConnectActivity.open(c) }
    private fun newThread(c: Context, project: String) { leaving(); ProjectThreadActivity.openNew(c, project) }

    fun openLink(c: Context, url: String) {
        if (c !is ProjectThreadActivity) leaving()
        try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { Toast.makeText(c, "Could not open the sheet", Toast.LENGTH_LONG).show() }
    }

    // One true line about the reading: never silent about old or missing data
    fun readLine(c: Context): String {
        val b = ProjectSheets.board
        return when {
            !ProjectSheets.connected(c) && b == null -> "The project sheets are not connected"
            b == null && ProjectSheets.loading -> "Reading the project sheets…"
            b == null -> "The project sheets were not read"
            ProjectSheets.error.isNotEmpty() -> "Could not refresh. Read " + ProjectBoard.agoLine(System.currentTimeMillis(), b.readAt)
            else -> "Read from the project sheets " + ProjectBoard.agoLine(System.currentTimeMillis(), b.readAt)
        }
    }

    fun projectsLine(c: Context): String {
        val b = ProjectSheets.board ?: return readLine(c)
        val ps = b.projects.filter { it.key != ProjectBoard.SHARED }
        return "${ps.count { it.ok }} of ${ps.size} sheets are up to date"
    }

    // [P001] Shown in place of the lists until there is something true to show
    private fun notReady(c: Context, b: LinearLayout): Boolean {
        if (ProjectSheets.board != null) return false
        val p = panel(c)
        when {
            !ProjectSheets.connected(c) -> {
                p.addView(words(c, "Connect the project sheets", 1.5f, heading = true))
                p.addView(words(c, "SINNOGRAM reads your Google Sheets live and keeps no copy. Paste your connection code once on this phone.", -1f, Look.sub),
                    wide(top = dp(c, 4)))
                p.addView(action(c, "Connect") { connect(c) }, wide(top = dp(c, 12)))
            }
            ProjectSheets.loading -> {
                p.addView(words(c, "Reading the project sheets…", 1f, heading = true))
                p.addView(words(c, "This can take up to a minute.", -1f, Look.sub), wide(top = dp(c, 4)))
            }
            else -> {
                p.addView(words(c, "The project sheets were not read", 1f, heading = true))
                p.addView(words(c, ProjectSheets.error.ifBlank { "Try again." }, -1f, Look.sub), wide(top = dp(c, 4)))
                p.addView(action(c, "Try again") { ProjectSheets.refresh(c) }, wide(top = dp(c, 12)))
                p.addView(action(c, "Connection", 1) { connect(c) }, wide(top = dp(c, 8)))
            }
        }
        b.addView(p, wide())
        return true
    }

    // B05: at the top, so that nobody has to scroll for it. It says when the sheets were read, or why they were not.
    private fun refreshRow(c: Context, b: LinearLayout) {
        val r = rowOf(c)
        val bad = ProjectSheets.error.isNotEmpty()
        r.addView(words(c, if (bad) ProjectSheets.error else readLine(c), -2f, if (bad) Look.badText else Look.sub), rest().apply { rightMargin = dp(c, 10) })
        val line = action(c, if (ProjectSheets.loading) "Reading…" else "Refresh", 1) { ProjectSheets.refresh(c) }
        line.setPadding(dp(c, 18), dp(c, 8), dp(c, 18), dp(c, 8))
        InfoMode.mark(line, "projects_refresh")
        r.addView(line, LinearLayout.LayoutParams(W, W))
        b.addView(r, wide(bottom = dp(c, 12)))
    }

    // B05: finishes one of his own assignments. With an older connection script it opens the checklist instead.
    fun finishButton(c: Context, p: ProjectBoard.Project, s: ProjectBoard.Step): View {
        val can = ProjectSheets.canTick
        val label = if (!can) "Open the checklist" else if (ProjectSheets.ticking == s) "Saving…" else "I finished this"
        return action(c, label, 1) {
            if (!can) ProjectSheets.board?.project(ProjectBoard.SHARED)?.url?.takeIf { it.isNotBlank() }?.let { openLink(c, it) }
            else ProjectSheets.tick(c, p, s) { err -> Toast.makeText(c, if (err == null) "Ticked in the sheet" else "Not ticked. $err", Toast.LENGTH_LONG).show() }
        }.also { it.contentDescription = "$label: ${s.title}"; InfoMode.mark(it, "projects_tick") }
    }

    // [P002] Home (B03): the projects that need you most, each with its count; before the sheets are read, what to do
    fun homeCard(c: Context, b: LinearLayout, margin: LinearLayout.LayoutParams, onOpen: (String) -> Unit) {
        val board = ProjectSheets.board
        val p = panel(c, 14, if (board == null) 14 else 4)
        InfoMode.mark(p, "home_minutes")
        if (board == null) {
            val on = ProjectSheets.connected(c)
            p.addView(words(c, if (!on) "Connect your project sheets" else if (ProjectSheets.loading) "Reading your projects…" else "Your projects were not read", 1f, heading = true))
            p.addView(words(c, if (!on) "Then your projects and what needs you show here." else ProjectSheets.error.ifBlank { "This can take up to a minute." }, -1f, Look.sub),
                wide(top = dp(c, 4)))
            if (!on) p.addView(action(c, "Connect") { connect(c) }, wide(top = dp(c, 10)))
            else if (!ProjectSheets.loading) p.addView(action(c, "Try again") { ProjectSheets.refresh(c) }, wide(top = dp(c, 10)))
        } else {
            val today = ProjectSheets.today()
            val rows = board.projects.map { it to it.items.count { i -> ProjectBoard.needOf(i, today) != null } }.sortedByDescending { it.second }.take(3)
            rows.forEachIndexed { n, (project, count) ->
                val r = rowOf(c).apply { minimumHeight = dp(c, 62); setPadding(0, dp(c, 8), 0, dp(c, 8)) }
                r.addView(codeTile(c, project.code))
                val t = column(c)
                t.addView(words(c, project.name, 0f, bold = true, lines = 1))
                t.addView(words(c, project.items.firstOrNull { ProjectBoard.needOf(it, today) != null }?.title ?: ProjectBoard.statusLine(project, today, System.currentTimeMillis()),
                    -2f, if (project.ok) Look.sub else Look.badText, lines = 1))
                r.addView(t, rest().apply { leftMargin = dp(c, 12); rightMargin = dp(c, 6) })
                if (count > 0) r.addView(TextView(c).apply {
                    text = ProjectBoard.needTag(count); typeface = Look.bold; gravity = Gravity.CENTER; setTextColor(Look.warnText); maxLines = 1
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, -2.5f)); setPadding(dp(c, 9), dp(c, 4), dp(c, 9), dp(c, 4)); background = Look.box(c, Look.warnBg, 13)
                })
                r.addView(icon(c, R.drawable.ic_nl_chevron, Look.sub, 20))
                tap(r, "${project.name}. ${ProjectBoard.needLine(count)}") { onOpen(project.key) }
                p.addView(r, wide())
                if (n < rows.size - 1) p.addView(hair(c))
            }
        }
        b.addView(p, margin)
    }

    fun hair(c: Context) = View(c).apply { setBackgroundColor(Look.line); layoutParams = LinearLayout.LayoutParams(M, maxOf(1, dp(c, 1))) }

    // [P003] The Bell: only what needs Ismail; routine talk between the AIs never comes here
    fun bell(c: Context, b: LinearLayout, phoneProblems: Int, onPhoneProblems: () -> Unit, redraw: () -> Unit) {
        if (phoneProblems > 0) {
            val p = panel(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            p.addView(iconTile(c, R.drawable.ic_nl_bell, Look.fillBad))
            val t = column(c)
            t.addView(words(c, "SINNOGRAM itself needs a look", 0f, bold = true))
            t.addView(words(c, if (phoneProblems == 1) "1 AI problem or reply finding" else "$phoneProblems AI problems or reply findings", -2f, Look.sub))
            p.addView(t, rest().apply { leftMargin = dp(c, 12) })
            p.addView(icon(c, R.drawable.ic_nl_chevron, Look.sub, 20))
            tap(p, "SINNOGRAM itself needs a look: $phoneProblems", onPhoneProblems)
            InfoMode.mark(p, "ai_bell")
            b.addView(p, wide(bottom = dp(c, 10)))
        }
        if (notReady(c, b)) return
        refreshRow(c, b)
        val needs = ProjectSheets.needs()
        val tasks = ProjectSheets.mine()
        val groups = listOf("All") + needs.map { it.second.group }.distinct() + (if (tasks.isEmpty()) emptyList() else listOf(TASKS))
        if (filter !in groups) filter = "All"
        if (needs.isNotEmpty() || tasks.isNotEmpty()) {
            val chips = rowOf(c)
            groups.forEach { g ->
                val on = g == filter
                val n = if (g == "All") needs.size + tasks.size else if (g == TASKS) tasks.size else needs.count { it.second.group == g }
                chips.addView(TextView(c).apply {
                    text = "$g $n"; typeface = Look.bold; gravity = Gravity.CENTER; minHeight = dp(c, 44)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, -1f)); setPadding(dp(c, 14), 0, dp(c, 14), 0)
                    setTextColor(if (on) 0xFFFFFFFF.toInt() else Look.ink); isSelected = on
                    background = Look.box(c, if (on) Look.fill else Look.neutral, 22)
                    setOnClickListener { if (!InfoMode.on) { filter = g; redraw() } }
                }, LinearLayout.LayoutParams(W, W).apply { rightMargin = dp(c, 8) })
            }
            b.addView(HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false; addView(chips) }, wide(bottom = dp(c, 12)))
        }
        val shown = needs.filter { filter == "All" || it.second.group == filter }
        if (needs.isEmpty() && tasks.isEmpty()) b.addView(panel(c).apply {
            addView(words(c, "Nothing needs you now", 1f, heading = true))
            addView(words(c, readLine(c), -1f, Look.sub), wide(top = dp(c, 4)))
        }, wide())
        shown.forEach { (i, n) ->
            val p = panel(c, 14, 13).apply { orientation = LinearLayout.HORIZONTAL }
            p.addView(codeTile(c, ProjectBoard.codeOf(i.project)))
            val t = column(c)
            t.addView(words(c, i.title, 0.5f, bold = true, lines = 3))
            val foot = rowOf(c)
            foot.addView(words(c, i.showId, -2f, Look.sub, lines = 1), rest())
            foot.addView(needChip(c, n))
            t.addView(foot, wide(top = dp(c, 6)))
            // A100: a decision is written in the source sheet until the app can prove it is Ismail, and the button says so
            val sheet = ProjectSheets.board?.project(i.project)?.url.orEmpty()
            if (ProjectBoard.opensSheet(n, ProjectSheets.canWrite) && sheet.isNotBlank())
                t.addView(action(c, "Open source sheet", 1) { openLink(c, sheet) }.also { InfoMode.mark(it, "bell_sheet") }, wide(top = dp(c, 10)))
            p.addView(t, rest().apply { leftMargin = dp(c, 12) })
            tap(p, "${ProjectBoard.codeOf(i.project)}. ${i.title}. ${n.label}") { openThread(c, i) }
            b.addView(p, wide(bottom = dp(c, 10)))
        }
        if (filter == "All" || filter == TASKS) tasks.forEach { (project, s) ->
            val p = panel(c, 14, 13).apply { orientation = LinearLayout.HORIZONTAL }
            p.addView(codeTile(c, project.code))
            val t = column(c)
            t.addView(words(c, s.title, 0.5f, bold = true))
            t.addView(words(c, listOf(s.milestone, s.note).filter { it.isNotBlank() }.joinToString(". "), -2f, Look.sub), wide(top = dp(c, 2)))
            t.addView(finishButton(c, project, s), wide(top = dp(c, 10)))
            p.addView(t, rest().apply { leftMargin = dp(c, 12) })
            b.addView(p, wide(bottom = dp(c, 10)))
        }
        b.addView(words(c, "Everyday talk between the AIs stays in the threads. It does not ring here.", -2f, Look.sub), wide(top = dp(c, 4)))
    }

    // [P004] Projects: what they all share on top, then one row per project
    fun projects(c: Context, b: LinearLayout, redraw: () -> Unit) {
        if (openProject != null && ProjectSheets.board?.project(openProject!!) != null) { project(c, b, redraw); return }
        openProject = null
        if (notReady(c, b)) return
        refreshRow(c, b)
        val board = ProjectSheets.board ?: return
        val today = ProjectSheets.today(); val now = System.currentTimeMillis()
        board.project(ProjectBoard.SHARED)?.let { s ->
            val p = panel(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; elevation = dp(c, 5).toFloat() }
            p.addView(iconTile(c, R.drawable.ic_nl_shared, Look.fillGreen))
            val t = column(c)
            t.addView(words(c, s.name, 0.5f, bold = true))
            t.addView(words(c, if (s.ok) "Rules, and problems that touch them all" else ProjectBoard.statusLine(s, today, now), -2f, if (s.ok) Look.sub else Look.badText))
            p.addView(t, rest().apply { leftMargin = dp(c, 12) })
            p.addView(icon(c, R.drawable.ic_nl_chevron, Look.sub, 20))
            tap(p, s.name) { openProject = s.key; tab = "Minutes"; redraw() }
            b.addView(p, wide(bottom = dp(c, 14)))
        }
        val list = panel(c, 16, 4)
        val rows = board.projects.filter { it.key != ProjectBoard.SHARED }
            .sortedByDescending { p -> p.items.count { ProjectBoard.needOf(it, today) != null } }
        rows.forEachIndexed { n, p ->
            val count = p.items.count { ProjectBoard.needOf(it, today) != null }
            val r = rowOf(c).apply { minimumHeight = dp(c, 76); setPadding(0, dp(c, 10), 0, dp(c, 10)) }
            r.addView(codeTile(c, p.code))
            val t = column(c)
            t.addView(words(c, p.name, 0.5f, bold = true, lines = 2))
            t.addView(words(c, ProjectBoard.statusLine(p, today, now), -2f, if (p.ok) Look.sub else Look.badText, lines = 2))
            if (p.steps.isNotEmpty()) {
                t.addView(ProjectProgress.bar(c, ProjectBoard.percent(p.steps)), LinearLayout.LayoutParams(M, dp(c, 7)).apply { topMargin = dp(c, 7) })
                t.addView(words(c, ProjectBoard.doneLine(p.steps), -2f, Look.sub), wide(top = dp(c, 3)))
            }
            r.addView(t, rest().apply { leftMargin = dp(c, 12); rightMargin = dp(c, 8) })
            r.addView(TextView(c).apply {
                text = if (count > 0) ProjectBoard.needTag(count) else if (p.ok) "OK" else "!"
                typeface = Look.bold; gravity = Gravity.CENTER; minWidth = dp(c, 30)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(c, -2f)); setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4))
                setTextColor(if (count > 0) Look.warnText else if (p.ok) Look.ink else 0xFFFFFFFF.toInt())
                background = Look.box(c, if (count > 0) Look.warnBg else if (p.ok) Look.neutral else Look.fillBad, 13)
            })
            tap(r, "${p.name}. ${ProjectBoard.statusLine(p, today, now)}. ${ProjectBoard.needLine(count)}") { openProject = p.key; tab = if (p.steps.isEmpty()) "Minutes" else "Progress"; redraw() }
            InfoMode.mark(r, "projects_row")
            list.addView(r, wide())
            if (n < rows.size - 1) list.addView(hair(c))
        }
        b.addView(list, wide())
        b.addView(action(c, "Connection", 1) { connect(c) }, wide(top = dp(c, 8)))
    }

    // [P005] One project: Progress (when it has a checklist), Minutes, Direction, Concerns, Closed (Shared has Rules in place of Direction)
    private fun project(c: Context, b: LinearLayout, redraw: () -> Unit) {
        val p = ProjectSheets.board?.project(openProject ?: return) ?: return
        val today = ProjectSheets.today()
        val shared = p.key == ProjectBoard.SHARED
        val names = if (shared) listOf("Minutes", "Rules", "Closed") else (if (p.steps.isEmpty()) emptyList() else listOf("Progress")) + listOf("Minutes", "Direction", "Concerns", "Closed")
        if (tab !in names) tab = "Minutes"
        b.addView(tabs(c, names, tab) { tab = it; redraw() }, wide(bottom = dp(c, 14)))
        refreshRow(c, b)
        if (!p.ok) b.addView(panel(c).apply {
            addView(words(c, ProjectBoard.statusLine(p, today, System.currentTimeMillis()), 0f, Look.badText, bold = true))
            addView(words(c, p.error, -1f, Look.sub), wide(top = dp(c, 4)))
            addView(action(c, "Try again") { ProjectSheets.refresh(c) }, wide(top = dp(c, 10)))
        }, wide(bottom = dp(c, 12)))
        val open = p.items.filter { !ProjectBoard.isClosed(it) }
        when (tab) {
            "Progress" -> ProjectProgress.draw(c, b, p, today, redraw)
            "Minutes" -> {
                val mine = open.filter { ProjectBoard.needOf(it, today) != null }
                val theirs = open - mine.toSet()
                if (mine.isNotEmpty()) { b.addView(words(c, "Your turn", 1.5f, heading = true), wide(bottom = dp(c, 8))); mine.forEach { b.addView(thread(c, it, today, true), wide(bottom = dp(c, 10))) } }
                if (theirs.isNotEmpty()) { b.addView(words(c, "Waiting for someone else", 1.5f, heading = true), wide(top = dp(c, 6), bottom = dp(c, 8))); theirs.forEach { b.addView(thread(c, it, today, false), wide(bottom = dp(c, 10))) } }
                if (open.isEmpty() && p.ok) b.addView(words(c, "No open threads.", 0f, Look.sub), wide(bottom = dp(c, 10)))
                b.addView(action(c, "Start a new thread", 1) { newThread(c, p.key) }, wide())
            }
            "Rules" -> {
                if (p.rules.isEmpty()) b.addView(words(c, "No shared rules were read.", 0f, Look.sub), wide())
                p.rules.forEach { r -> b.addView(panel(c).apply {
                    addView(words(c, r.id, -2f, Look.brandText, bold = true)); addView(words(c, r.topic, 0.5f, bold = true)); addView(words(c, r.text, -1f, Look.sub), wide(top = dp(c, 4)))
                }, wide(bottom = dp(c, 10))) }
            }
            "Direction" -> lines(c, b, open.filter { it.next.isNotBlank() }, "No next steps are written in this sheet.") { "Next: " + it.next }
            "Concerns" -> lines(c, b, open.filter { ProjectBoard.hasConcern(it, today) }, "No concerns are written in this sheet.") {
                it.blockers.ifBlank { ProjectBoard.turnOf(it, today) } }
            else -> lines(c, b, p.items.filter { ProjectBoard.isClosed(it) }, "Nothing is closed yet.") {
                it.minutes.lastOrNull()?.let { m -> m.kind + " " + m.at } ?: it.decision.ifBlank { it.status } }
        }
        if (p.url.isNotBlank()) b.addView(action(c, "Open sheet", 1) { openLink(c, p.url) }.also { InfoMode.mark(it, "projects_sheet") }, wide(top = dp(c, 10)))
    }

    // [P006] Chats > Projects and Chats > General: the same threads as in Projects, grouped by project (read from the same place, no copy)
    fun discussions(c: Context, b: LinearLayout, general: Boolean, openProjectOf: (String) -> Unit) {
        if (notReady(c, b)) return
        val today = ProjectSheets.today()
        val board = ProjectSheets.board ?: return
        refreshRow(c, b)
        val groups = board.projects.filter { (it.key == ProjectBoard.SHARED) == general }.map { p -> p to p.items.filter { !ProjectBoard.isClosed(it) } }.filter { it.second.isNotEmpty() }
            .sortedByDescending { (_, items) -> items.count { ProjectBoard.needOf(it, today) != null } }
        if (groups.isEmpty()) b.addView(words(c, if (general) "No open threads that touch all projects." else "No open project discussions.", 0f, Look.sub), wide(bottom = dp(c, 10)))
        groups.forEach { (p, items) ->
            val h = rowOf(c).apply { minimumHeight = dp(c, 48) }
            h.addView(words(c, p.name, 1f, heading = true, lines = 1), rest())
            h.addView(words(c, "Open project", -1f, Look.brandText, bold = true))
            tap(h, "Open project " + p.name) { tab = "Minutes"; openProject = p.key; openProjectOf(p.key) }
            b.addView(h, wide(top = dp(c, 4)))
            val list = panel(c, 14, 4)
            items.sortedBy { ProjectBoard.needOf(it, today) == null }.forEachIndexed { n, i ->
                if (n > 0) list.addView(hair(c))
                val need = ProjectBoard.needOf(i, today)
                val r = rowOf(c).apply { minimumHeight = dp(c, 68); setPadding(0, dp(c, 8), 0, dp(c, 8)) }
                r.addView(codeTile(c, p.code))
                val t = column(c)
                t.addView(words(c, i.title, 0f, bold = true, lines = 2))
                t.addView(words(c, i.showId + " · turn: " + ProjectBoard.turnOf(i, today), -2f, if (need != null) Look.badText else Look.sub, lines = 1))
                r.addView(t, rest().apply { leftMargin = dp(c, 12); rightMargin = dp(c, 6) })
                r.addView(icon(c, R.drawable.ic_nl_chevron, Look.sub, 20))
                tap(r, "${p.name}. ${i.title}. ${ProjectBoard.turnOf(i, today)}") { openThread(c, i) }
                list.addView(r, wide())
            }
            b.addView(list, wide(bottom = dp(c, 10)))
        }
        if (general) b.addView(action(c, "Start a new thread", 1) { newThread(c, ProjectBoard.SHARED) }, wide())
    }

    // Underlined tabs, as in the SVT app
    fun tabs(c: Context, names: List<String>, on: String, onPick: (String) -> Unit): View {
        val r = LinearLayout(c).apply { background = Look.box(c, Look.card, 12) }
        names.forEach { n ->
            val col = column(c)
            col.addView(TextView(c).apply {
                text = n; gravity = Gravity.CENTER; minHeight = dp(c, 45); maxLines = 1
                setTextSize(TypedValue.COMPLEX_UNIT_SP, minOf(sp(c, -1f), if (names.size > 4) 13f else 16f)); typeface = if (n == on) Look.bold else Look.regular
                setTextColor(if (n == on) Look.ink else Look.sub)
            }, LinearLayout.LayoutParams(M, W))
            col.addView(View(c).apply { setBackgroundColor(if (n == on) Look.ACCENT else 0) }, LinearLayout.LayoutParams(M, dp(c, 3)))
            col.isSelected = n == on
            tap(col, n) { onPick(n) }
            r.addView(col, LinearLayout.LayoutParams(0, W, 1f))
        }
        return r
    }

    private fun lines(c: Context, b: LinearLayout, items: List<ProjectBoard.Item>, empty: String, line: (ProjectBoard.Item) -> String) {
        if (items.isEmpty()) { b.addView(words(c, empty, 0f, Look.sub), wide(bottom = dp(c, 10))); return }
        items.forEach { i ->
            val p = panel(c)
            p.addView(words(c, i.showId, -2f, Look.brandText, bold = true))
            p.addView(words(c, i.title, 0.5f, bold = true, lines = 3), wide(top = dp(c, 2)))
            p.addView(words(c, line(i), -1f, Look.sub, lines = 5), wide(top = dp(c, 4)))
            tap(p, i.showId + ". " + i.title) { openThread(c, i) }
            b.addView(p, wide(bottom = dp(c, 10)))
        }
    }

    private fun thread(c: Context, i: ProjectBoard.Item, today: String, mine: Boolean): View {
        val p = panel(c)
        val top = rowOf(c)
        top.addView(words(c, i.showId, -2f, Look.brandText, bold = true), rest())
        val need = ProjectBoard.needOf(i, today)
        if (need != null) top.addView(needChip(c, need))
        else i.minutes.lastOrNull()?.let { top.addView(words(c, it.at, -2f, Look.sub)) }
        p.addView(top, wide())
        p.addView(words(c, i.title, 1f, bold = true, lines = 3), wide(top = dp(c, 6)))
        val now = i.minutes.lastOrNull()?.let { it.from + ": " + it.text } ?: if (mine) i.next else ""
        if (now.isNotBlank()) p.addView(words(c, now, -1f, Look.sub, lines = 3), wide(top = dp(c, 4)))
        if (mine) p.addView(action(c, "Read and answer") { openThread(c, i) }, wide(top = dp(c, 10)))
        else {
            val who = ProjectBoard.turnOf(i, today)
            val r = rowOf(c)
            r.addView(TextView(c).apply {
                text = who.take(2); gravity = Gravity.CENTER; typeface = Look.bold; setTextColor(Look.ink)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f); background = Look.box(c, Look.neutral, 14)
            }, LinearLayout.LayoutParams(dp(c, 28), dp(c, 28)))
            r.addView(words(c, "$who · " + i.status.ifBlank { "Open" }, -1f, Look.sub, lines = 2), rest().apply { leftMargin = dp(c, 8) })
            p.addView(r, wide(top = dp(c, 8)))
        }
        tap(p, "${i.showId}. ${i.title}. ${ProjectBoard.turnOf(i, today)}") { openThread(c, i) }
        return p
    }
}
