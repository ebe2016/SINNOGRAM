/*
 * File: GroupReadBar.kt
 * Purpose: B16 (SIN-A19.01) – the bar that stands over WhatsApp while a group is being read (asked by Ismail, 29 Dec 2026, 18:38).
 * What it does: Before, nothing showed that SINNOGRAM was reading. Now a bar at the bottom of WhatsApp says where the person is:
 *               "Open the group, then press its name at the top"; on Group info a button "Read this group"; while it reads the
 *               number of people found so far; at the end "Check the list", which goes back to SINNOGRAM. Stop ends it at any time.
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

    fun reset() { step = Step.FIND; said = ""; hide() }

    // Called by the Accessibility service while a visit is reading. Cheap: at most three looks a second.
    fun look(svc: WaAccessibilityService, force: Boolean = false) {
        if (!GroupReadSession.consented || !GroupReadSession.reading) { hide(); return }
        val now = System.currentTimeMillis()
        if (!force && now - lastLook < 300) return
        lastLook = now
        if (step == Step.READING) return
        if (svc.whatsAppRoot() == null) { hide(); return }
        val info = GroupMemberReader.onGroupInfo(svc)
        if (step == Step.FIND && info) step = Step.READY
        else if (step == Step.READY && !info) step = Step.FIND
        show(svc)
    }

    private fun read(svc: WaAccessibilityService) {
        if (step == Step.READING) return
        step = Step.READING
        show(svc)
        Thread {
            val got = try { GroupMemberReader.readAll(svc) { s ->
                val full = GroupContacts.fillMissing(svc.applicationContext, s.members)
                main.post { GroupReadSession.replaceAll(s.groupName, full); if (step == Step.READING) show(svc) }
            } } catch (_: Exception) { null }
            main.post {
                if (!GroupReadSession.reading) { reset(); return@post }
                step = if (got == null && GroupReadSession.members.isEmpty()) Step.FIND else Step.DONE
                show(svc)
            }
        }.start()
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
        val now = step.name + n
        if (shown != null && now == said) return
        said = now
        val v = view(svc, step, n, GroupReadSession.groupName, { read(svc) }, { check(svc) }, { stop(svc) })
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
    fun view(c: Context, step: Step, count: Int, group: String, read: () -> Unit, check: () -> Unit, stop: () -> Unit): View {
        val box = ProjectsUi.panel(c)
        val people = if (count == 1) "1 person" else "$count people"
        box.addView(ProjectsUi.words(c, "SINNOGRAM · WhatsApp group info", -1f, Look.sub, true))
        box.addView(ProjectsUi.words(c, when (step) {
            Step.FIND -> "Step 1: open the group, then press its name at the top."
            Step.READY -> "Step 2: this is the group. Press the button to read its people."
            Step.READING -> "Reading… $people so far. Do not touch the screen."
            Step.DONE -> "✓ Finished: $people" + if (group.isBlank()) "" else " in $group"
        }, 0f, Look.ink, true))
        val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        fun add(label: String, primary: Boolean, weight: Float, go: () -> Unit) = line.addView(UiKit.button(c, label, primary) { go() }.apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply { if (line.childCount > 0) leftMargin = UiKit.dp(c, 8) }
        })
        if (step == Step.READY) add("Read this group", true, 2f, read)
        if (step == Step.DONE) { add("Check the list", true, 2f, check); add("Read again", false, 1.4f, read) }
        add("Stop", false, 1f, stop)
        box.addView(line)
        box.contentDescription = null
        return box
    }
}
