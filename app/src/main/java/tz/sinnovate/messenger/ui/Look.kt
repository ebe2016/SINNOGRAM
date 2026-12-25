/*
 * File: Look.kt
 * Purpose: SIN-A08 / SIN-A07 – the one place for the new look: colours (light and dark), fonts and small drawings.
 * What it does: Holds the colours agreed with Ismail on 24 Dec 2026 in the SVT app style. Every colour is read when a
 *               screen is drawn, so the same screen follows light or dark. sync() reads the phone's night mode (or the
 *               choice in Settings, all supported versions) and loads the two fonts, Sora for headings and Plus Jakarta Sans for text
 *               (both SIL Open Font License). Text colours and fill colours are separate: text on a card gets lighter
 *               in the dark, a filled button stays dark enough for white words.
 *               The top bar has the four agreed styles (B03): muted navy with a warm page (first choice), warm white, pale
 *               blue, dark green-blue. The page behind the cards goes with the style.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-25 (B02) top bar styles, SIN-A07.02
 * Changed: 2026-12-25 (B03) the four styles Ismail agreed (light V1 and dark V1), SIN-A07.03
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build

object Look {
    const val MODE_DEVICE = "device"
    const val MODE_LIGHT = "light"
    const val MODE_DARK = "dark"
    // Stored words of B02 are kept: "blue" is now the muted navy, "white" the warm white, "grey" the pale blue
    const val TOP_BLUE = "blue"
    const val TOP_WHITE = "white"
    const val TOP_GREY = "grey"
    const val TOP_TEAL = "teal"
    val TOPS = listOf(TOP_BLUE to "Muted navy", TOP_WHITE to "Warm white", TOP_GREY to "Pale blue", TOP_TEAL to "Dark green-blue")

    @Volatile var top = TOP_BLUE
        private set

    @Volatile var dark = false
        private set

    @Volatile var regular: Typeface = Typeface.DEFAULT
        private set
    @Volatile var bold: Typeface = Typeface.DEFAULT_BOLD
        private set
    @Volatile var heading: Typeface = Typeface.DEFAULT_BOLD
        private set
    private var fontsLoaded = false
    var redrawPanel: (() -> Unit)? = null      // the floating panel, when it is on screen

    // Call before drawing: from App (start, and when the phone changes) and from each main screen
    // Use the saved preference, not the current activity's possibly stale override.
    // When following the phone, resolve the delivered configuration after Android
    // has cleared any app-only override. Resources.getSystem() is not a reliable
    // independent system-theme probe while the app is in a forced night mode.
    fun deviceDark(ctx: Context): Boolean {
        val resources = if (Build.VERSION.SDK_INT < 31) ctx.applicationContext.resources else ctx.resources
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return night == Configuration.UI_MODE_NIGHT_YES
    }

    fun effectiveDark(ctx: Context): Boolean = when (Prefs(ctx).lookMode) {
        MODE_LIGHT -> false
        MODE_DARK -> true
        else -> deviceDark(ctx)
    }

    // Android 8–11 have no per-application UiModeManager API. Override only the
    // night bits in the activity/overlay context; never change system-wide settings.
    fun themedContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 31 || Prefs(base).lookMode == MODE_DEVICE) return base
        val override = Configuration().apply {
            uiMode = (base.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (effectiveDark(base)) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        return base.createConfigurationContext(override)
    }

    fun sync(ctx: Context) {
        dark = effectiveDark(ctx)
        top = Prefs(ctx).topStyle
        if (fontsLoaded) return
        try {
            regular = ctx.resources.getFont(R.font.jakarta_regular)
            bold = ctx.resources.getFont(R.font.jakarta_bold)
            heading = ctx.resources.getFont(R.font.sora_semibold)
        } catch (_: Exception) { }
        fontsLoaded = true
    }

    // All supported Android versions have the same three choices. Persisted by
    // Settings before applying. Android 12+ uses the platform app-only API.
    fun apply(ctx: Context, mode: String) {
        val was = dark
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                (ctx.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).setApplicationNightMode(when (mode) {
                    MODE_LIGHT -> UiModeManager.MODE_NIGHT_NO
                    MODE_DARK -> UiModeManager.MODE_NIGHT_YES
                    else -> UiModeManager.MODE_NIGHT_AUTO
                })
            } catch (_: Exception) { }
        }
        sync(ctx.applicationContext)
        if (was != dark) Look.redrawPanel?.invoke()
        // Settings calls apply only after a changed selection. Recreate even
        // when the new colour matches the current one, to release a forced context.
        if (Build.VERSION.SDK_INT < 31 && ctx is Activity) ctx.recreate()
    }

    // [P001] The phone's own status bar gets the colour of the top bar, and dark signs when the top bar is light.
    // Screens with a see-through status bar (the share box) are left alone.
    @Suppress("DEPRECATION")
    fun statusBar(act: Activity) {
        val w = act.window ?: return
        if (android.graphics.Color.alpha(w.statusBarColor) == 0) return
        w.statusBarColor = head
        val v = w.decorView
        val light = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        v.systemUiVisibility = if (headOnDark) v.systemUiVisibility and light.inv() else v.systemUiVisibility or light
    }

    private fun c(light: Long, night: Long): Int = (if (dark) night else light).toInt()

    // Surfaces
    val ground: Int get() = if (warm) c(0xFFFAF9F6, 0xFF0D151E) else cool
    private val cool: Int get() = c(0xFFF3F6FA, 0xFF0D151E)
    private val warm: Boolean get() = top != TOP_GREY && top != TOP_TEAL      // navy and white have a warm page behind the cards
    val card: Int get() = c(0xFFFFFFFF, 0xFF182431)        // cards, sheets, fields
    val soft: Int get() = c(0xFFF7FAFD, 0xFF1D2B3A)        // a quiet card inside a card
    val tint: Int get() = c(0xFFEAF3FD, 0xFF1D3856)        // selected, gentle highlight
    val neutral: Int get() = c(0xFFE8EEF5, 0xFF26364A)     // unselected chips, round initials
    val line: Int get() = c(0xFFE6ECF3, 0xFF2A3A4A)        // thin lines
    val edge: Int get() = c(0xFFD5DEE8, 0xFF2A3A4A)        // card and bar edges

    // Words
    val ink: Int get() = c(0xFF0F1923, 0xFFEEF3F8)
    val sub: Int get() = c(0xFF536070, 0xFFA9B8C7)
    val brandText: Int get() = c(0xFF1558A8, 0xFFA6CFF8)
    val okText: Int get() = c(0xFF366E0F, 0xFFA5DD62)
    val badText: Int get() = c(0xFF8A2B12, 0xFFFFB09A)
    val redText: Int get() = c(0xFFC0392B, 0xFFFF9C8F)
    val warnText: Int get() = c(0xFF8A5200, 0xFFFFCB7D)

    // Fills with white words on them
    val head: Int get() = when (top) { TOP_WHITE -> c(0xFFFFFDF9, 0xFF161D25); TOP_GREY -> c(0xFFEEF4FA, 0xFF1A2634); TOP_TEAL -> c(0xFF163242, 0xFF132A37); else -> c(0xFF1C3557, 0xFF1A2C4A) }
    val headInk: Int get() = if (top == TOP_WHITE || top == TOP_GREY) c(0xFF0F1923, 0xFFEEF3F8) else 0xFFFFFFFF.toInt()
    val headSub: Int get() = if (top == TOP_WHITE || top == TOP_GREY) c(0xFF4A5766, 0xFFB4C1CE) else 0xFFD9E3EE.toInt()
    val headLine: Int get() = when (top) { TOP_WHITE -> c(0xFFE6E0D5, 0xFF2A3541); TOP_GREY -> c(0xFFD6E2EF, 0xFF2C3B4C); else -> head }   // the thin line under it
    val headOnDark: Boolean get() = dark || (top != TOP_WHITE && top != TOP_GREY)
    val headRound: Int get() = if (headOnDark) 0x1FFFFFFF else 0xFFFFFFFF.toInt()              // the round buttons on it
    val headRing: Int get() = if (headOnDark) 0x40FFFFFF else c(0xFFD8DEE6, 0xFF3A4A5C)
    val me: Int get() = when (top) { TOP_BLUE -> 0xFFF3E7D3.toInt(); TOP_TEAL -> 0xFFEAF1F4.toInt(); else -> fill }          // the circle with your letters
    val meInk: Int get() = when (top) { TOP_BLUE, TOP_TEAL -> 0xFF1C3557.toInt(); else -> 0xFFFFFFFF.toInt() }
    val headKey: Int get() = if (headOnDark) 0x33FFFFFF else 0x1F0F1923                        // a pressed-in button on it
    val fill: Int get() = c(0xFF1558A8, 0xFF2A6CB8)
    val fillDeep: Int get() = c(0xFF0B3A6B, 0xFF28527F)
    val fillGreen: Int get() = c(0xFF3F7D12, 0xFF3F7D12)
    val fillBad: Int get() = c(0xFF8A2B12, 0xFF8A2B12)
    const val HEAD_SUB = 0xFFEAF4FF.toInt()

    // A100: one steady colour for each project, so it is known at a glance. White words on it, light and dark.
    private val projectColors = intArrayOf(0xFF1558A8.toInt(), 0xFF146B6B.toInt(), 0xFF5B45B0.toInt(), 0xFF9A3B12.toInt(), 0xFF7A2E6E.toInt(), 0xFF3D5166.toInt())
    fun project(code: String): Int = when (code) {
        "ALL" -> fillGreen
        "SIN" -> projectColors[0]
        "SVT" -> projectColors[1]
        "ERM" -> projectColors[2]
        "PEP" -> projectColors[3]
        "SCR" -> projectColors[4]
        else -> projectColors[3 + (code.sumOf { it.code } % 3)]
    }

    // The bright green mark (dark words on it)
    const val ACCENT = 0xFF80CE28.toInt()
    const val ON_ACCENT = 0xFF13290A.toInt()

    // Amber = can be fixed
    val warnBg: Int get() = c(0xFFFFF4E0, 0xFF3A2C12)
    val warnEdge: Int get() = c(0xFFB26A00, 0xFFB98232)
    val okBg: Int get() = c(0xFFEAF3DE, 0xFF22361A)
    // B03: the four small number tiles of Inbox on Home
    val okTile: Int get() = c(0xFFE3F4E5, 0xFF183A24)
    val okTileInk: Int get() = c(0xFF1D6B34, 0xFF8FDDA5)
    val plumTile: Int get() = c(0xFFF0EAFB, 0xFF2E2650)
    val plumInk: Int get() = c(0xFF5B45B0, 0xFFC4B5F7)
    val stroke: Int get() = c(0x331558A8, 0x33A6CFF8)

    // A rounded box, optionally with a thin edge
    fun box(ctx: Context, color: Int, radiusDp: Int, edgeColor: Int? = null, edgeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            val d = ctx.resources.displayMetrics.density
            setColor(color)
            cornerRadius = radiusDp * d
            if (edgeColor != null) setStroke((edgeDp * d).toInt().coerceAtLeast(1), edgeColor)
        }
}
