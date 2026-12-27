/*
 * File: BubbleTap.kt
 * Purpose: Decide whether a floating-icon touch is a tap, a drag, or a long press (A023, A024).
 * What it does: Pure rules, mirrored by tools/test_bubble_tap.py (which also reads the numbers
 *               below from this file, so they cannot drift).
 *               - startsDrag: the finger is past the touch slop AND it is not a quick jitter
 *                 (a press under 300 ms that stayed within 2.5 x slop is still a tap).
 *               - onRelease: after a drag -> DRAG_END; a press held 500 ms or less -> TAP;
 *                 a longer press that never moved -> IGNORE (a long press is not a tap).
 *               - restY (B09, SIN-A14): where the icon may rest. Not on the top strip of the app underneath
 *                 (its bell and profile picture live there), and at most a third down a low screen.
 */
package tz.sinnovate.messenger

import kotlin.math.abs
import kotlin.math.hypot

object BubbleTap {
    const val TAP_MAX_MS = 300L
    const val LONG_PRESS_MS = 500L
    const val JITTER_SLOP_FACTOR = 2.5f

    const val TOP_CLEAR_DP = 150

    enum class Release { TAP, DRAG_END, IGNORE }

    fun slopPx(systemSlop: Int, sixDp: Int): Int = maxOf(systemSlop, sixDp)

    fun startsDrag(dx: Float, dy: Float, heldMs: Long, slopPx: Int): Boolean {
        if (abs(dx) <= slopPx && abs(dy) <= slopPx) return false
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val quickJitter = heldMs <= TAP_MAX_MS && dist <= slopPx * JITTER_SLOP_FACTOR
        return !quickJitter
    }

    fun onRelease(dragStarted: Boolean, isUp: Boolean, heldMs: Long): Release = when {
        !isUp -> Release.IGNORE
        dragStarted -> Release.DRAG_END
        heldMs <= LONG_PRESS_MS -> Release.TAP
        else -> Release.IGNORE
    }

    // B09 (SIN-A14): the resting height; topClearPx is TOP_CLEAR_DP in pixels
    fun restY(y: Int, topClearPx: Int, screenH: Int): Int = maxOf(y, minOf(topClearPx, screenH / 3))
}
