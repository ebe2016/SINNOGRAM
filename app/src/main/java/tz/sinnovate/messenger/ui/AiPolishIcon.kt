/*
 * File: AiPolishIcon.kt
 * Purpose: Small ✨ AI icon at the end of every text field the user writes in; tap = polish that field's text.
 * What it does: - attach(field): if AiPolish says the field is prose (never secrets, numbers, search, links, …),
 *                 draws the sparkle as the field's end icon (compound drawable, so dialogs and overlay windows
 *                 need no layout change) and listens for taps on it without disturbing typing or selection;
 *               - tap: sends the field's text to the configured AI (AiClient.askWithFallback, same providers and
 *                 keys as the other polish buttons) with AiPolish.system(), and puts the polished text back in
 *                 the same field; image prompt boxes use the image-prompt wording;
 *               - long-press the icon: Undo – restores the text as it was before the last polish;
 *               - scan(root): attaches the icon to every EditText under a view. install() watches every activity
 *                 window, and every dialog / floating window built with a SINNOGRAM context is watched through
 *                 Window.Callback.onContentChanged, so fields in dialogs, panels and re-rendered screens get the
 *                 icon too (plain EditText fields included).
 * Created: 2026-12-22
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ActionMode
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.SearchEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.EditText
import android.widget.Toast
import java.util.WeakHashMap

object AiPolishIcon {

    private val main = Handler(Looper.getMainLooper())
    private val undo = WeakHashMap<EditText, MutableList<String>>()
    private val busy = WeakHashMap<EditText, Boolean>()
    private val watched = WeakHashMap<View, Boolean>()
    private val pending = WeakHashMap<View, Runnable>()

    // [P001] Watch every activity window, and wrap each new window callback so dialogs and floating windows are scanned
    fun install(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, s: Bundle?) { watch(a) }
            override fun onActivityResumed(a: Activity) { watch(a) }
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }

    private fun watch(a: Activity) {
        try {
            wrapCallback(a.window)
            watchRoot(a.window.decorView)
        } catch (_: Exception) { }
    }

    /** Put our wrapper around a window's callback (once), keeping the original callback's behaviour. */
    fun wrapCallback(w: Window?) {
        val win = w ?: return
        val cb = win.callback ?: return
        if (cb is ScanCallback) return
        win.callback = ScanCallback(cb, win)
    }

    /** True for contexts that belong to SINNOGRAM itself (activities, the overlay service), not other apps' windows. */
    fun ours(ctx: Context): Boolean {
        var c: Context? = ctx
        var depth = 0
        while (c != null && depth < 8) {
            if (c.javaClass.name.startsWith("tz.sinnovate.messenger")) return true
            c = (c as? ContextWrapper)?.baseContext
            depth++
        }
        return ctx.packageName == "tz.sinnovate.messenger" && ctx is android.app.Service
    }

    /** Scan [root] now and whenever its layout changes (new fields, dialog content, re-rendered panels). */
    fun watchRoot(root: View) {
        scan(root)
        if (watched.containsKey(root)) return
        watched[root] = true
        root.viewTreeObserver.addOnGlobalLayoutListener {
            // coalesce bursts of layout passes into one scan
            pending.remove(root)?.let { main.removeCallbacks(it) }
            val r = Runnable { try { scan(root) } catch (_: Exception) { } }
            pending[root] = r
            main.postDelayed(r, 120)
        }
    }

    /** Attach the icon to every eligible EditText under [v]. */
    fun scan(v: View) {
        if (v is EditText) { attach(v); return }
        if (v is ViewGroup) for (i in 0 until v.childCount) scan(v.getChildAt(i))
    }

    fun attach(e: EditText) {
        if (e.getTag(R.id.ai_polish_attached) != null) return
        if (e.tag == "sinno_search_input" || e.tag == "sinno_gear_search") return
        if (!ours(e.context)) return
        val hint = e.hint?.toString() ?: ""
        if (!AiPolish.eligible(hint, e.inputType)) return
        e.setTag(R.id.ai_polish_attached, true)
        val ctx = e.context
        val icon = ctx.getDrawable(R.drawable.ic_ai_polish)?.mutate() ?: return
        val size = UiKit.dp(ctx, 20)
        icon.setBounds(0, 0, size, size)
        icon.setTint(UiKit.GREEN)
        e.setCompoundDrawablesRelative(e.compoundDrawablesRelative[0], e.compoundDrawablesRelative[1], icon, e.compoundDrawablesRelative[3])
        e.compoundDrawablePadding = UiKit.dp(ctx, 6)
        e.contentDescription = (e.contentDescription?.toString()?.plus(". ") ?: "") + "AI polish icon at the end: tap to polish, long-press to undo"

        var downOnIcon = false
        var longFired = false
        var longTask: Runnable? = null
        e.setOnTouchListener { v, ev ->
            val field = v as EditText
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downOnIcon = field.isEnabled && onIcon(field, ev)
                    longFired = false
                    if (downOnIcon) {
                        longTask = Runnable {
                            longFired = true
                            field.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                            undoLast(field)
                        }
                        main.postDelayed(longTask!!, 550)
                        return@setOnTouchListener true
                    }
                }
                MotionEvent.ACTION_MOVE -> if (downOnIcon && !onIcon(field, ev)) { longTask?.let { main.removeCallbacks(it) }; downOnIcon = false }
                MotionEvent.ACTION_UP -> if (downOnIcon) {
                    longTask?.let { main.removeCallbacks(it) }
                    downOnIcon = false
                    if (!longFired) polish(field)
                    return@setOnTouchListener true
                }
                MotionEvent.ACTION_CANCEL -> { longTask?.let { main.removeCallbacks(it) }; downOnIcon = false }
            }
            false
        }
    }

    private fun onIcon(e: EditText, ev: MotionEvent): Boolean {
        val d: Drawable = e.compoundDrawablesRelative[2] ?: return false
        val w = d.bounds.width()
        val slop = UiKit.dp(e.context, 12)
        val rtl = e.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val x = ev.x
        return if (rtl) x <= e.paddingLeft + w + slop
        else x >= e.width - e.paddingRight - w - slop && x <= e.width
    }

    fun undoLast(e: EditText) {
        val stack = undo[e]
        if (stack.isNullOrEmpty()) { toast(e, "Nothing to undo"); return }
        val prev = stack.removeAt(stack.size - 1)
        e.setText(prev)
        e.setSelection(e.text.length)
        toast(e, "Polish undone")
    }

    fun polish(e: EditText) {
        if (busy[e] == true) return
        val text = e.text.toString().trim()
        if (text.isEmpty()) { toast(e, "Write something first, then tap ✨ to polish it"); return }
        // Safety net: never send the content of a secret or non-prose field
        if (!AiPolish.eligible(e.hint?.toString() ?: "", e.inputType)) return
        val app = e.context.applicationContext
        val prefs = Prefs(app)
        if (AiClient.PROVIDERS.none { prefs.apiKey(it).isNotBlank() }) { toast(e, "Add an AI key in Settings → AI first"); return }
        val image = AiPolish.isImagePrompt(e.hint?.toString() ?: "")
        val sent = text.take(AiPolish.MAX_INPUT)
        busy[e] = true
        setTint(e, UiKit.MUTED)
        toast(e, "Polishing…")
        Thread {
            val result = try {
                val (_, raw) = AiClient.askWithFallback(prefs, AiPolish.system(image), listOf(AiClient.Msg("user", AiPolish.userMessage(sent, image))))
                Pair(AiPolish.clean(AiClient.splitOfficer(raw).first), null)
            } catch (ex: Exception) {
                Pair(null, AutoReplyLog.scrub(ex.message ?: "AI failed"))
            }
            main.post {
                busy[e] = false
                setTint(e, UiKit.GREEN)
                val out = result.first
                when {
                    out == null -> toast(e, "Could not polish: " + result.second)
                    !AiPolish.usable(sent, out) -> toast(e, "The AI did not return a polished text. Your text is unchanged.")
                    out == text -> toast(e, "Your text is already clear")
                    e.text.toString().trim() != text -> toast(e, "The text changed while polishing, so it was not replaced")
                    else -> {
                        undo.getOrPut(e) { mutableListOf() }.add(e.text.toString())
                        e.setText(out)
                        e.setSelection(e.text.length)
                        toast(e, "Polished ✨  Long-press the icon to undo")
                    }
                }
            }
        }.start()
    }

    private fun setTint(e: EditText, color: Int) { e.compoundDrawablesRelative[2]?.setTint(color) }

    private fun toast(e: EditText, s: String) { Toast.makeText(e.context, s, Toast.LENGTH_SHORT).show() }

    // Window callback wrapper: forwards everything, and scans the window when its content is set or laid out
    private class ScanCallback(private val base: Window.Callback, private val win: Window) : Window.Callback {
        private fun scanSoon() {
            try {
                if (!ours(win.context)) return
                val decor = win.decorView ?: return
                decor.post { try { watchRoot(decor) } catch (_: Exception) { } }
            } catch (_: Exception) { }
        }
        override fun onContentChanged() { base.onContentChanged(); scanSoon() }
        override fun onWindowFocusChanged(hasFocus: Boolean) { base.onWindowFocusChanged(hasFocus); if (hasFocus) scanSoon() }
        override fun onAttachedToWindow() { base.onAttachedToWindow(); scanSoon() }
        override fun onDetachedFromWindow() { base.onDetachedFromWindow() }
        override fun dispatchKeyEvent(event: KeyEvent): Boolean = base.dispatchKeyEvent(event)
        override fun dispatchKeyShortcutEvent(event: KeyEvent): Boolean = base.dispatchKeyShortcutEvent(event)
        override fun dispatchTouchEvent(event: MotionEvent): Boolean = base.dispatchTouchEvent(event)
        override fun dispatchTrackballEvent(event: MotionEvent): Boolean = base.dispatchTrackballEvent(event)
        override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean = base.dispatchGenericMotionEvent(event)
        override fun dispatchPopulateAccessibilityEvent(event: AccessibilityEvent): Boolean = base.dispatchPopulateAccessibilityEvent(event)
        override fun onCreatePanelView(featureId: Int): View? = base.onCreatePanelView(featureId)
        override fun onCreatePanelMenu(featureId: Int, menu: Menu): Boolean = base.onCreatePanelMenu(featureId, menu)
        override fun onPreparePanel(featureId: Int, view: View?, menu: Menu): Boolean = base.onPreparePanel(featureId, view, menu)
        override fun onMenuOpened(featureId: Int, menu: Menu): Boolean = base.onMenuOpened(featureId, menu)
        override fun onMenuItemSelected(featureId: Int, item: MenuItem): Boolean = base.onMenuItemSelected(featureId, item)
        override fun onWindowAttributesChanged(attrs: WindowManager.LayoutParams) = base.onWindowAttributesChanged(attrs)
        override fun onPanelClosed(featureId: Int, menu: Menu) = base.onPanelClosed(featureId, menu)
        override fun onSearchRequested(): Boolean = base.onSearchRequested()
        override fun onSearchRequested(searchEvent: SearchEvent): Boolean = base.onSearchRequested(searchEvent)
        override fun onWindowStartingActionMode(callback: ActionMode.Callback): ActionMode? = base.onWindowStartingActionMode(callback)
        override fun onWindowStartingActionMode(callback: ActionMode.Callback, type: Int): ActionMode? = base.onWindowStartingActionMode(callback, type)
        override fun onActionModeStarted(mode: ActionMode) = base.onActionModeStarted(mode)
        override fun onActionModeFinished(mode: ActionMode) = base.onActionModeFinished(mode)
    }
}
