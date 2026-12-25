/*
 * File: ProjectProgress.kt
 * Purpose: SIN-A08.06 – the progress of one project: a ticked checklist with a Gantt chart beside it.
 * What it does: Draws, for each milestone, its assignments with a tick when finished, who does it, and on the right a bar for its
 *               days. Buttons choose everything, what is ongoing or not finished, and who does the work. It shows what ProjectSheets
 *               read from the "Project Checklist" tab. Ismail may tick his own assignments; everybody else ticks in the sheet.
 * Created: 2026-12-25 (B04)
 * Changed: 2026-12-25 (B05): "I finished this" under his own assignments (SIN-A08.07)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

object ProjectProgress {
    private const val M = ViewGroup.LayoutParams.MATCH_PARENT
    private const val W = ViewGroup.LayoutParams.WRAP_CONTENT
    private const val LIST = 1.35f          // the checklist is a little wider than the chart
    private var show = "Everything"
    private var who = ""                    // empty = everyone
    private fun dp(c: Context, v: Int) = UiKit.dp(c, v)

    // A thin bar that fills with the finished part
    fun bar(c: Context, percent: Int): View = LinearLayout(c).apply {
        background = Look.box(c, Look.neutral, 4); clipToOutline = true
        addView(View(c).apply { background = Look.box(c, Look.fillGreen, 4) }, LinearLayout.LayoutParams(0, M, percent.toFloat()))
        addView(View(c), LinearLayout.LayoutParams(0, M, (100 - percent).toFloat()))
    }

    fun draw(c: Context, b: LinearLayout, p: ProjectBoard.Project, today: String, redraw: () -> Unit) {
        val steps = p.steps
        val waiting = steps.count { it.mine }
        // [P001] How far the whole project is
        val head = ProjectsUi.panel(c)
        val top = ProjectsUi.rowOf(c)
        top.addView(ProjectsUi.words(c, "${ProjectBoard.percent(steps)}%", 13f, heading = true))
        val t = ProjectsUi.column(c)
        t.addView(ProjectsUi.words(c, ProjectBoard.doneLine(steps), 0.5f, bold = true))
        t.addView(ProjectsUi.words(c, if (waiting == 0) "Nothing waits for you" else "$waiting waiting for you", -1f, if (waiting == 0) Look.sub else Look.warnText))
        top.addView(t, LinearLayout.LayoutParams(0, W, 1f).apply { leftMargin = dp(c, 14) })
        head.addView(top, ProjectsUi.wide())
        head.addView(bar(c, ProjectBoard.percent(steps)), LinearLayout.LayoutParams(M, dp(c, 9)).apply { topMargin = dp(c, 10) })
        b.addView(head, ProjectsUi.wide(bottom = dp(c, 12)))
        // [P002] What to show
        val people = ProjectBoard.peopleOf(steps)
        if (who !in people) who = ""
        val chips = LinearLayout(c)
        listOf("Everything", "Ongoing", "Not finished").forEachIndexed { n, name ->
            chips.addView(chip(c, name, name == show) { show = name; redraw() }, LinearLayout.LayoutParams(0, W, 1f).apply { if (n > 0) leftMargin = dp(c, 6) })
        }
        InfoMode.mark(chips, "projects_progress")
        b.addView(chips, ProjectsUi.wide(bottom = dp(c, 10)))
        // Who does the work; the number counts what is left for each
        b.addView(ProjectsUi.words(c, "Who does it", -2f, Look.sub, bold = true), ProjectsUi.wide(bottom = dp(c, 4)))
        val names = LinearLayout(c)
        (listOf("") + people).forEach { n ->
            val left = steps.count { !it.done && (n.isEmpty() || it.who.trim() == n) }
            val v = chip(c, (if (n.isEmpty()) "Everyone" else if (n == ProjectBoard.OWNER) "You" else n) + " " + left, n == who) { who = n; redraw() }
            v.setPadding(dp(c, 14), dp(c, 4), dp(c, 14), dp(c, 4))
            v.contentDescription = (if (n.isEmpty()) "Everyone" else n) + ", $left not finished"
            names.addView(v, LinearLayout.LayoutParams(W, W).apply { rightMargin = dp(c, 6) })
        }
        InfoMode.mark(names, "projects_who")
        b.addView(HorizontalScrollView(c).apply { isHorizontalScrollBarEnabled = false; addView(names) }, ProjectsUi.wide(bottom = dp(c, 10)))
        // [P003] The days along the top of the chart
        val span = ProjectBoard.spanOf(steps, today)
        val first = LocalDate.parse(span.first)
        val days = LinearLayout(c).apply { setPadding(dp(c, 14), 0, dp(c, 14), 0); gravity = Gravity.CENTER_VERTICAL }
        days.addView(ProjectsUi.words(c, first.month.getDisplayName(TextStyle.FULL, Locale.UK) + " " + first.year, -2f, Look.sub, bold = true), LinearLayout.LayoutParams(0, W, LIST))
        days.addView(Chart(c, span, null, null, 0, true).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, LinearLayout.LayoutParams(0, dp(c, 24), 1f))
        b.addView(days, ProjectsUi.wide(bottom = dp(c, 4)))
        // [P004] One card for each milestone
        var cards = 0
        steps.map { it.milestone }.distinct().forEach { m ->
            val all = steps.filter { it.milestone == m }
            val rows = ProjectBoard.stepsFor(all, show, who, today)
            if (rows.isEmpty()) return@forEach
            cards++
            val card = ProjectsUi.panel(c, 14, 6)
            val dated = all.filter { it.dated }
            val name = ProjectsUi.column(c)
            name.addView(ProjectsUi.words(c, m, 1f, heading = true))
            name.addView(ProjectsUi.words(c, ProjectBoard.doneLine(all), -2f, Look.sub))
            card.addView(line(c, name, Chart(c, span, dated.minOfOrNull { it.start.trim() }, dated.maxOfOrNull { it.end.trim() }, Look.fill, false, thin = true)), ProjectsUi.wide())
            rows.forEach { s -> card.addView(ProjectsUi.hair(c)); card.addView(row(c, s, span), ProjectsUi.wide())
                if (s.mine) card.addView(ProjectsUi.finishButton(c, p, s), ProjectsUi.wide(bottom = dp(c, 10))) }
            b.addView(card, ProjectsUi.wide(bottom = dp(c, 12)))
        }
        if (cards == 0) b.addView(ProjectsUi.panel(c).apply { addView(ProjectsUi.words(c, "Nothing here now.", 0f, Look.sub)) }, ProjectsUi.wide(bottom = dp(c, 12)))
        b.addView(ProjectsUi.words(c, "Green is finished, blue is planned, orange waits for you. The red line is today. You tick your own work here; everyone else ticks his in the Project Checklist sheet.", -2f, Look.sub), ProjectsUi.wide(bottom = dp(c, 6)))
    }

    private fun chip(c: Context, name: String, on: Boolean, tap: () -> Unit) = TextView(c).apply {
        text = name; typeface = Look.bold; gravity = Gravity.CENTER; minHeight = dp(c, 46); isSelected = on
        setTextSize(TypedValue.COMPLEX_UNIT_SP, minOf(UiKit.textSize(c) - 1.5f, 15f)); setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4))
        setTextColor(if (on) 0xFFFFFFFF.toInt() else Look.ink); background = Look.box(c, if (on) Look.fill else Look.neutral, 14)
        setOnClickListener { if (!InfoMode.on) tap() }
    }

    private fun line(c: Context, left: View, chart: Chart) = LinearLayout(c).apply {
        addView(left, LinearLayout.LayoutParams(0, W, LIST).apply { topMargin = dp(c, 9); bottomMargin = dp(c, 9); rightMargin = dp(c, 10) })
        addView(chart, LinearLayout.LayoutParams(0, M, 1f))
    }

    private fun row(c: Context, s: ProjectBoard.Step, span: ProjectBoard.Span): View {
        val left = LinearLayout(c)
        val size = dp(c, 24)
        left.addView(FrameLayout(c).apply {
            background = if (s.done) Look.box(c, Look.fillGreen, 7) else GradientDrawable().apply { cornerRadius = dp(c, 7).toFloat(); setStroke(dp(c, 2), if (s.mine) Look.warnEdge else Look.sub) }
            if (s.done) addView(ProjectsUi.icon(c, R.drawable.ic_nl_tick, 0xFFFFFFFF.toInt(), 18), FrameLayout.LayoutParams(dp(c, 18), dp(c, 18), Gravity.CENTER))
        }, LinearLayout.LayoutParams(size, size))
        val t = ProjectsUi.column(c)
        t.addView(ProjectsUi.words(c, s.title, -0.5f, if (s.done) Look.sub else Look.ink))
        t.addView(ProjectsUi.words(c, listOf(s.who, s.note).filter { it.isNotBlank() }.joinToString(". "), -2.5f, if (s.mine) Look.warnText else Look.sub, bold = s.mine))
        left.addView(t, LinearLayout.LayoutParams(0, W, 1f).apply { leftMargin = dp(c, 9) })
        val color = if (s.done) Look.fillGreen else if (s.mine) Look.warnEdge else Look.brandText
        return line(c, left, Chart(c, span, s.start.trim().takeIf { s.dated }, s.end.trim().takeIf { s.dated }, color, false)).apply {
            contentDescription = (if (s.done) "Finished. " else "Not finished. ") + s.title + ". " + s.who + (if (s.dated) ". From ${s.start} to ${s.end}" else ". No date yet")
            isFocusable = true
        }
    }

    // The chart part of one row, or the day numbers above it
    class Chart(c: Context, private val span: ProjectBoard.Span, private val from: String?, private val to: String?, private val color: Int,
                private val head: Boolean, private val thin: Boolean = false) : View(c) {
        private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12.5f, c.resources.displayMetrics) }
        override fun onDraw(g: Canvas) {
            val day = width.toFloat() / span.days
            if (head) {
                val every = (span.days + 6) / 7
                ink.textAlign = Paint.Align.CENTER
                for (n in 0 until span.days step every) {
                    ink.color = if (n == span.today) Look.redText else Look.sub; ink.typeface = Look.bold
                    g.drawText(LocalDate.parse(span.first).plusDays(n.toLong()).dayOfMonth.toString(), day * (n + 0.5f), height / 2f - (ink.ascent() + ink.descent()) / 2, ink)
                }
                return
            }
            ink.color = Look.line; ink.strokeWidth = dp(context, 1).toFloat()
            val grid = if (span.days > 40) 7 else 1
            for (n in 0 until span.days step grid) g.drawLine(day * n, 0f, day * n, height.toFloat(), ink)
            if (from == null || to == null) {
                if (!thin) { ink.color = Look.sub; ink.typeface = Look.regular; ink.textAlign = Paint.Align.LEFT; g.drawText("No date yet", dp(context, 6).toFloat(), height / 2f - (ink.ascent() + ink.descent()) / 2, ink) }
                return
            }
            if (!thin) { ink.color = Look.redText; ink.strokeWidth = dp(context, 2).toFloat(); g.drawLine(day * (span.today + 0.5f), 0f, day * (span.today + 0.5f), height.toFloat(), ink) }
            val h = dp(context, if (thin) 7 else 13).toFloat()
            ink.color = color
            g.drawRoundRect(day * span.at(from), height / 2f - h / 2, day * (maxOf(span.at(to), span.at(from)) + 1), height / 2f + h / 2, h / 2, h / 2, ink)
        }
    }
}
