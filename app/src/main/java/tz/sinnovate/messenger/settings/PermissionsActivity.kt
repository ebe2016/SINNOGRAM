/*
 * File: PermissionsActivity.kt
 * Purpose: SIN-A23 – one question for all permissions, then one page after another (agreed with Ismail on 29 Dec 2026,
 *          17:51 to 17:54; drawing docs/design/SINNOGRAM_PERMISSIONS_ver001.html).
 * What it does: ASK lists what is off and asks once. STEP shows one permission: why, where to press, a small picture, and the
 *               button that opens Android's page; when the user comes back and it is on, the next step stands ready. If it is
 *               still off the page says so and offers Android's lock (Allow restricted settings) first. END says what is on.
 *               openOne() is the short way from a feature or from Settings and goes back there. The question comes up by
 *               itself once only. Nothing is ever switched on by the app: Android lets only the user do that.
 * Created: 2026-12-29 (B16)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class PermissionsActivity : LookActivity() {

    companion object {
        private const val EXTRA_MODE = "mode"
        private const val EXTRA_ID = "id"
        private const val ASK = "ask"
        private const val REST = "rest"
        private const val ONE = "one"
        private const val REQ = 2316

        fun intent(ctx: Context, id: String): Intent = Intent(ctx, PermissionsActivity::class.java)
            .putExtra(EXTRA_MODE, ONE).putExtra(EXTRA_ID, id)

        fun openOne(ctx: Context, id: String): Boolean = start(ctx, intent(ctx, id))
        fun openRest(ctx: Context): Boolean = start(ctx, Intent(ctx, PermissionsActivity::class.java).putExtra(EXTRA_MODE, REST))

        // The one question, by itself: once, when something is off and no PIN screen is up
        fun offerOnce(act: Activity): Boolean {
            if (act.isFinishing || PermissionCheck.offered(act)) return false
            try { if (Prefs(act).locked || PermissionCheck.off(act).isEmpty()) return false } catch (_: Exception) { return false }
            PermissionCheck.setOffered(act)
            return start(act, Intent(act, PermissionsActivity::class.java).putExtra(EXTRA_MODE, ASK))
        }

        private fun start(ctx: Context, i: Intent): Boolean {
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try { ctx.startActivity(i); true } catch (_: Exception) { false }
        }
    }

    private enum class Page { ASK, STEP, END }

    private var page = Page.ASK
    private var mode = ASK
    private var steps = ArrayList<String>()
    private var at = 0
    private var asked = ArrayList<String>()        // the short questions Android is asking now
    private var refused = ArrayList<String>()      // Android asks these no more: they go through App info
    private var gone = ""                          // the page of Android that was opened, until the user is back
    private var still = false
    private var lockAsk = false
    private var lockHelp = false
    private val main = Handler(Looper.getMainLooper())
    private val sw get() = PermissionCheck.swahili(this)
    private val step get() = steps.getOrNull(at) ?: ""

    // ---------- [P001] start, keep, come back ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        take(intent)
        // Android may end the app when a permission changes: the place is kept
        savedInstanceState?.let { b ->
            page = try { Page.valueOf(b.getString("page") ?: "ASK") } catch (_: Exception) { Page.ASK }
            mode = b.getString("mode") ?: mode
            steps = b.getStringArrayList("steps") ?: steps
            refused = b.getStringArrayList("refused") ?: refused
            at = b.getInt("at"); gone = b.getString("gone") ?: ""
            still = b.getBoolean("still"); lockAsk = b.getBoolean("lockAsk"); lockHelp = b.getBoolean("lockHelp")
        }
        TextScale.bind(this) { if (!isFinishing) draw() }
        draw()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("page", page.name); out.putString("mode", mode); out.putStringArrayList("steps", steps)
        out.putStringArrayList("refused", refused); out.putInt("at", at); out.putString("gone", gone)
        out.putBoolean("still", still); out.putBoolean("lockAsk", lockAsk); out.putBoolean("lockHelp", lockHelp)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        take(intent); draw()
    }

    override fun onDestroy() { TextScale.removeListener(this); super.onDestroy() }

    private fun take(i: Intent?) {
        mode = i?.getStringExtra(EXTRA_MODE) ?: ASK
        when (mode) {
            ONE -> begin(PermissionCheck.wayFor(this, i?.getStringExtra(EXTRA_ID)?.takeIf { it in PermissionCheck.IDS } ?: "a11y"))
            REST -> begin(PermissionCheck.way(this))
            else -> page = Page.ASK
        }
    }

    private fun begin(way: List<String>) {
        steps = ArrayList(way); at = 0; refused.clear(); clear()
        page = if (steps.isEmpty()) Page.END else Page.STEP
    }

    private fun clear() { gone = ""; still = false; lockAsk = false; lockHelp = false }

    override fun onResume() {
        super.onResume()
        // Android needs a moment to write the switch down
        if (gone.isNotEmpty()) main.postDelayed({ if (!isFinishing && !isDestroyed) back() }, 350L)
        else if (page != Page.STEP) draw()       // one permission was switched on from the list
    }

    private fun back() {
        val was = gone
        if (was.isEmpty()) return
        gone = ""
        when {
            was == "try" -> { lockHelp = false; lockAsk = false }
            was == PermissionCheck.GATE -> lockAsk = true
            PermissionCheck.isOn(this, step) -> { next(); return }
            // first the question about the battery, then the background limit: that is progress, not a mistake
            was == "battery" && SetupScan.ignoringBattery(this) -> still = false
            else -> still = true
        }
        draw()
    }

    private fun next() {
        clear(); at++
        // passed already, for example two switches on one page
        while (at < steps.size && step in PermissionCheck.IDS && PermissionCheck.isOn(this, step)) at++
        if (at >= steps.size) { if (mode == ONE) { finish(); return }; page = Page.END }
        draw()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (InfoMode.consumeBack()) return
        if (page != Page.STEP) { finish(); return }
        clear()
        if (at > 0) at-- else if (mode == ASK) page = Page.ASK else { finish(); return }
        draw()
    }

    // ---------- [P002] open Android's page, or let Android ask ----------
    private fun go() {
        val id = step
        val ask = (if (id == PermissionCheck.QUICK) PermissionCheck.SHORT else listOf(id).filter { it in PermissionCheck.SHORT && it !in refused })
            .filter { PermissionCheck.asks(this, it) }
        if (ask.isNotEmpty()) {
            asked = ArrayList(ask)
            if ("post" in ask) Prefs(this).notifPermissionAsked = true
            try { requestPermissions(ask.flatMap { PermissionCheck.names(it).toList() }.toTypedArray(), REQ); return } catch (_: Exception) { }
        }
        if (id == PermissionCheck.QUICK) { next(); return }
        gone = id
        press(id).let { lines -> toast(lines.getOrElse(maxOf(0, lines.size - 2)) { "" }) }
        val opened = if (id in refused) try { startActivity(PermissionCheck.appInfo(this)); true } catch (_: Exception) { false }
            else PermissionCheck.open(this, id)
        if (!opened) { gone = ""; still = true; draw() }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ) return
        val no = asked.filter { !PermissionCheck.isOn(this, it) }
        asked.clear()
        // Android asks no more (refused twice): the way is App info, Permissions
        val shut = no.filter { id -> PermissionCheck.names(id).firstOrNull()?.let { !shouldShowRequestPermissionRationale(it) } ?: true }
        shut.filterTo(refused) { it !in refused }
        when {
            step == PermissionCheck.QUICK -> { steps.addAll(at + 1, shut); next() }
            no.isEmpty() -> next()
            else -> { still = true; draw() }
        }
    }

    // ---------- [P003] the screens ----------
    private fun w(key: String, vararg put: Pair<String, Any>) = PermissionWords.ui(key, sw, *put)
    private fun words(s: String, d: Float = 0f, color: Int = Look.ink, bold: Boolean = false, heading: Boolean = false) = ProjectsUi.words(this, s, d, color, bold, heading)
    private fun dp(v: Int) = UiKit.dp(this, v)
    private fun gap(top: Int, bottom: Int = 0) = ProjectsUi.wide(dp(top), dp(bottom))
    private fun toast(s: String) { if (s.isNotEmpty()) Toast.makeText(this, s, Toast.LENGTH_LONG).show() }
    private fun big(s: String) = words(s, 5f, bold = true, heading = true)

    private fun draw() = when (page) { Page.ASK -> drawAsk(); Page.STEP -> drawStep(); Page.END -> drawEnd() }

    // The shell: title, EN | SW, the content, and the buttons that stay in sight at the bottom
    private fun shell(title: String, back: Boolean, vararg buttons: View): LinearLayout {
        val c = UiKit.screen(this, title, onGear = null, onBack = if (back) ({ onBackPressed() }) else null, showGear = false)
        val root = (c.parent as ScrollView).parent as LinearLayout
        val bar = root.getChildAt(0) as LinearLayout
        val t = if (back) 1 else 0
        while (bar.childCount > t + 1) bar.removeViewAt(t + 1)      // this page keeps to one thing: only the language stays
        bar.addView(PermissionsUi.language(this, true) { draw() })
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Look.card)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            buttons.forEachIndexed { i, b -> addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { if (i > 0) leftMargin = dp(10) }) }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return c
    }

    private fun drawAsk() {
        val off = PermissionCheck.off(this)
        if (off.isEmpty()) { page = Page.END; drawEnd(); return }
        val c = shell("SINNOGRAM", false, ProjectsUi.action(this, w("later"), 1) { finish() },
            ProjectsUi.action(this, w("yes")) { begin(PermissionCheck.way(this)); draw() })
        c.addView(big(w("askHead")))
        c.addView(words(w("askLine")), gap(8, 10))
        c.addView(list(off, false))
        c.addView(words(w("askFoot"), -1.5f, Look.sub), gap(10))
    }

    private fun list(ids: List<String>, tap: Boolean): View = ProjectsUi.panel(this, 14, 4).apply {
        ids.forEachIndexed { i, id ->
            if (i > 0) addView(ProjectsUi.hair(this@PermissionsActivity))
            addView(PermissionsUi.row(this@PermissionsActivity, id, if (tap) ({ PermissionsActivity.openOne(this@PermissionsActivity, id); Unit }) else null))
        }
    }

    // Which lines "where to press" belong to this step now
    private fun press(id: String): List<String> {
        val key = when {
            id in refused -> "blocked"
            id == "battery" && SetupScan.ignoringBattery(this) -> "bg"
            id == "post" && !PermissionCheck.asks(this, id) -> "postpage"
            id in PermissionCheck.SHORT -> "one"
            else -> id
        }
        return PermissionWords.STEPS.getValue(key).press[if (sw) 1 else 0]
    }

    private fun drawStep() {
        val id = step
        val n = if (sw) 1 else 0
        val own = PermissionWords.STEPS[id]?.takeIf { it.name[0].isNotEmpty() }
        val p = PermissionWords.PERMS[id]
        val name = own?.name?.get(n) ?: p?.name?.get(n) ?: ""
        val why = own?.why?.get(n) ?: p?.why?.get(n) ?: ""
        val question = id == PermissionCheck.QUICK || (id !in refused && PermissionCheck.asks(this, id)) || (id == "battery" && !SetupScan.ignoringBattery(this))
        val c = shell(if (steps.size > 1) w("step", "n" to at + 1, "m" to steps.size) else w("title"), true,
            ProjectsUi.action(this, w("skip"), 1) { next() }, ProjectsUi.action(this, w(if (question) "askNow" else "open")) { go() })
        if (steps.size > 1) c.addView(progress(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply { bottomMargin = dp(14) })
        c.addView(ProjectsUi.rowOf(this).apply {
            addView(PermissionsUi.tile(this@PermissionsActivity, id, 44))
            addView(big(name), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(12) })
        })
        c.addView(words(why), gap(10, 4))
        if (id == PermissionCheck.GATE && lockHelp) c.addView(warn(w("gateHelp"), false,
            ProjectsUi.action(this, w("gateTry"), 1) { gone = "try"; if (!PermissionCheck.open(this, lockedOne())) { gone = ""; draw() } },
            ProjectsUi.action(this, w("gateYes"), 1) { lockDone() }), gap(8))
        else if (id == PermissionCheck.GATE && lockAsk) c.addView(warn(w("gateAsk"), true,
            ProjectsUi.action(this, w("gateYes")) { lockDone() }, ProjectsUi.action(this, w("gateNo"), 1) { lockHelp = true; draw() }), gap(8))
        if (still) {
            val first = (id == "a11y" || id == "notif") && android.os.Build.VERSION.SDK_INT >= 33
            c.addView(if (!first) warn(w("still"), true) else warn(w("still"), true, words(w("refused"), -0.5f, Look.warnText),
                ProjectsUi.action(this, w("refusedGo"), 1) { PermissionCheck.setLockOpen(this, false); steps.add(at, PermissionCheck.GATE); clear(); draw() }), gap(8))
        }
        if (id == PermissionCheck.QUICK) c.addView(list(PermissionCheck.SHORT.filter { PermissionCheck.asks(this, it) }, false), gap(8))
        c.addView(words(w("where"), 0f, bold = true, heading = true), gap(14, 2))
        press(id).forEachIndexed { i, s ->
            c.addView(ProjectsUi.rowOf(this).apply {
                gravity = Gravity.TOP
                addView(words("${i + 1}", -1f, 0xFFFFFFFF.toInt(), true).apply { gravity = Gravity.CENTER; background = Look.box(this@PermissionsActivity, Look.fill, 14) },
                    LinearLayout.LayoutParams(dp(28), dp(28)))
                addView(words(s), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(10) })
            }, gap(8))
        }
        c.addView(picture(id, question), gap(14))
    }

    private fun lockDone() { PermissionCheck.setLockOpen(this, true); next() }
    private fun lockedOne() = steps.drop(at + 1).firstOrNull { it == "a11y" || it == "notif" } ?: "a11y"

    private fun warn(s: String, strong: Boolean, vararg more: View): View = ProjectsUi.column(this).apply {
        background = Look.box(this@PermissionsActivity, Look.warnBg, 14, Look.warnEdge)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(words(s, -0.5f, Look.warnText, strong))
        more.forEach { addView(it, gap(10)) }
    }

    private fun progress(): View = LinearLayout(this).apply {
        background = Look.box(this@PermissionsActivity, Look.neutral, 4)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        weightSum = steps.size.toFloat()
        addView(View(this@PermissionsActivity).apply { background = Look.box(this@PermissionsActivity, Look.fillGreen, 4) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, at.toFloat()))
    }

    // [P004] The small picture of Android's page, with a ring on the place to press (Android's own English words)
    private fun picture(id: String, question: Boolean): View = ProjectsUi.column(this).apply {
        val act = this@PermissionsActivity
        val ring = Look.warnEdge
        background = Look.box(act, Look.soft, 14, Look.edge)
        setPadding(dp(12), dp(10), dp(12), dp(12))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        fun line(s: String, end: String, on: Boolean) = ProjectsUi.rowOf(act).apply {
            background = Look.box(act, Look.card, 10, if (on) ring else Look.line, if (on) 3 else 1)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addView(words(s, -1f, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (end == "switch") addView(View(act).apply { background = Look.box(act, Look.sub, 11) }, LinearLayout.LayoutParams(dp(38), dp(22)))
            else if (end.isNotEmpty()) addView(words(end, 0f, bold = true))
        }
        when {
            id == PermissionCheck.GATE -> { addView(line("App info", "⋮", true)); addView(line("Allow restricted settings", "", true), gap(8).apply { leftMargin = dp(70) }) }
            id in refused -> { addView(line("App info", "", false)); addView(line("Permissions", "›", true), gap(8)) }
            question -> { addView(line(if (id == "battery") "Let app always run in background?" else "Allow SINNOGRAM to …?", "", false)); addView(line("Allow", "", true), gap(8)) }
            id == "battery" -> { addView(line("Battery", "›", true)); addView(line("Unrestricted", "", true), gap(8)) }
            id == "install" -> addView(line("Allow from this source", "switch", true))
            id == "a11y" -> { addView(line("Installed apps", "›", false)); addView(line("SINNOGRAM", "switch", true), gap(8)) }
            else -> addView(line("SINNOGRAM", "switch", true))
        }
    }

    private fun drawEnd() {
        val off = PermissionCheck.off(this)
        val all = PermissionCheck.IDS.size
        val c = shell(w("title"), false, ProjectsUi.action(this, w("finish")) { finish() })
        c.addView(big(if (off.isEmpty()) "✔  " + w("doneAll") else w("doneSome", "n" to all - off.size, "m" to all)).apply { gravity = Gravity.CENTER }, gap(24))
        c.addView(words(w("doneLine"), -0.5f, Look.sub).apply { gravity = Gravity.CENTER }, gap(8, 16))
        if (off.isNotEmpty()) c.addView(list(off, true))
    }
}
