/*
 * File: GroupReadBar.kt
 * Purpose: B16 (SIN-A19.01) – the bar that stands over WhatsApp while a group is being read (asked by Ismail, 29 Dec 2026, 18:38).
 * What it does: Before, nothing showed that SINNOGRAM was reading. Now a bar at the bottom of WhatsApp says where the person is:
 *               "Open the group you want"; when a chat is open, its name with a tick and a cross (18:46: a group may be opened by
 *               mistake). NOTHING IS READ BEFORE THE TICK. After it SINNOGRAM opens Group info itself and counts the people while it
 *               reads; at the end "Check the list" goes back to SINNOGRAM. The cross leaves that chat. Stop ends it at any time.
 *               The bar shows only over WhatsApp, only after "I agree" on this visit. It is drawn by the Accessibility service,
 *               so it needs no other permission.
 * Created: 2026-12-29 (B16)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout

object GroupReadBar {

    enum class Step { FIND, READY, READING, DONE }

    private val main = Handler(Looper.getMainLooper())
    private var step = Step.FIND
    private var shown: View? = null
    private var shownBy: WindowManager? = null
    private var said = ""
    private var lastLook = 0L
    private var chosen = ""     // the name of the chat or group in sight
    private var refused = ""    // the cross was pressed on this name
    private var note = ""       // why the last try did not work

    fun reset() { step = Step.FIND; said = ""; chosen = ""; refused = ""; note = ""; hide() }

    // Called by the Accessibility service while a visit is reading. Cheap: at most three looks a second.
    fun look(svc: WaAccessibilityService, force: Boolean = false) {
        if (!GroupReadSession.consented || !GroupReadSession.reading) { hide(); return }
        val now = System.currentTimeMillis()
        if (!force && now - lastLook < 300) return
        lastLook = now
        if (step == Step.READING) return
        if (svc.whatsAppRoot() == null) { hide(); return }
        if (step != Step.DONE) {
            val open = GroupMemberReader.nameInSight(svc)
            if (open.isNotEmpty() && open != chosen) note = ""
            if (open.isEmpty()) refused = ""
            chosen = open
            step = if (open.isNotEmpty() && open != refused) Step.READY else Step.FIND
        }
        show(svc)
    }

    private fun read(svc: WaAccessibilityService) {
        if (step == Step.READING) return
        val name = chosen
        step = Step.READING
        note = ""
        // another group than before: begin an empty list
        if (!GroupReadSession.groupName.equals(name, ignoreCase = true)) { GroupReadSession.members.clear(); GroupReadSession.groupName = name }
        show(svc)
        Thread {
            val got = try { if (!GroupMemberReader.openInfo(svc)) null else GroupMemberReader.readAll(svc) { s ->
                val full = GroupContacts.fillMissing(svc.applicationContext, s.members)
                main.post { GroupReadSession.replaceAll(name, full); if (step == Step.READING) show(svc) }
            } } catch (_: Exception) { null }
            main.post {
                if (!GroupReadSession.reading) { reset(); return@post }
                step = if (GroupReadSession.members.isEmpty()) Step.READY else Step.DONE
                if (step == Step.READY) note = if (got == null) "This is not a group, or its people cannot be seen. Press the name at the top, then the tick again." else "No people were found here. Press the tick again."
                show(svc)
            }
        }.start()
    }

    // the cross: leave this chat and choose another one
    private fun refuse(svc: WaAccessibilityService) {
        refused = chosen
        step = Step.FIND
        note = ""
        show(svc)
        try { svc.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK) } catch (_: Exception) { }
    }

    private fun check(svc: WaAccessibilityService) {
        step = Step.FIND
        hide()
        GroupReadActivity.review(svc)
    }

    private fun stop(svc: WaAccessibilityService) {
        GroupReadSession.stopReading()
        reset()
        GroupReadActivity.review(svc)
    }

    private fun show(svc: WaAccessibilityService) {
        val n = GroupReadSession.members.size
        val now = step.name + n + chosen + note
        if (shown != null && now == said) return
        said = now
        val v = view(svc, step, n, if (step == Step.DONE) GroupReadSession.groupName else chosen, { read(svc) }, { check(svc) }, { stop(svc) }, { refuse(svc) }, note)
        try {
            val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            hide()
            said = now
            wm.addView(v, WindowManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.BOTTOM })
            shown = v; shownBy = wm
        } catch (_: Exception) { shown = null }
    }

    fun hide() {
        val v = shown ?: return
        try { shownBy?.removeView(v) } catch (_: Exception) { }
        shown = null; said = ""
    }

    // The bar itself; also drawn in the screen test, without WhatsApp
    fun view(c: Context, step: Step, count: Int, group: String, read: () -> Unit, check: () -> Unit, stop: () -> Unit, refuse: () -> Unit = {}, note: String = ""): View {
        val box = ProjectsUi.panel(c)
        val people = if (count == 1) "1 person" else "$count people"
        box.addView(ProjectsUi.words(c, "SINNOGRAM · WhatsApp group info", -1f, Look.sub, true))
        box.addView(ProjectsUi.words(c, when (step) {
            Step.FIND -> "Open the group you want."
            Step.READY -> "You chose: $group"
            Step.READING -> "Reading $group… $people so far. Do not touch the screen."
            Step.DONE -> "✓ Finished: $people" + if (group.isBlank()) "" else " in $group"
        }, 0f, Look.ink, true))
        val more = when {
            note.isNotEmpty() -> note
            step == Step.FIND -> "Nothing is read yet."
            step == Step.READY -> "Is this the right group? Nothing is read before you press ✓."
            else -> ""
        }
        if (more.isNotEmpty()) box.addView(ProjectsUi.words(c, more, -0.5f, if (note.isNotEmpty()) Look.badText else Look.sub))
        val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun add(label: String, primary: Boolean, weight: Float, go: () -> Unit) = line.addView(UiKit.button(c, label, primary) { go() }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply { if (line.childCount > 0) leftMargin = UiKit.dp(c, 8) }
        })
        if (step == Step.READY) { add("✓ Read it", true, 1.5f, read); add("✕ Not this one", false, 1.7f, refuse) }
        if (step == Step.DONE) { add("Check the list", true, 2f, check); add("Read again", false, 1.4f, read) }
        add("Stop", false, 1f, stop)
        box.addView(line)
        box.contentDescription = null
        return box
    }
}
