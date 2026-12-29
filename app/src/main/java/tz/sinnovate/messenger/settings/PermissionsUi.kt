/*
 * File: PermissionsUi.kt
 * Purpose: SIN-A23 – the shared pieces of Permissions / Ruhusa: the part in Settings, one line of a permission, and the
 *          card that comes up where a feature needs a permission.
 * What it does: fill() draws the part in Settings: title, one line, how many are on, "Switch on the rest", and every
 *               permission with On or its button. needCard() says which permission is missing and leads straight to it.
 *               language() is the small switch EN | SW of this part only.
 * Created: 2026-12-29 (B16)
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object PermissionsUi {
    private const val W = ViewGroup.LayoutParams.WRAP_CONTENT
    private fun dp(c: Context, v: Int) = UiKit.dp(c, v)
    fun icon(id: String): Int = when (id) {
        "notif" -> R.drawable.ic_perm_notif
        "a11y" -> R.drawable.ic_perm_a11y
        "overlay" -> R.drawable.ic_perm_overlay
        "usage" -> R.drawable.ic_perm_usage
        "battery" -> R.drawable.ic_perm_battery
        "contacts" -> R.drawable.ic_perm_contacts
        "photos" -> R.drawable.ic_perm_photos
        "mic" -> R.drawable.ic_perm_mic
        "install" -> R.drawable.ic_perm_install
        PermissionCheck.GATE -> R.drawable.ic_perm_lock
        else -> R.drawable.ic_perm_post
    }

    // [P001] The switch EN | SW
    fun language(c: Context, onDark: Boolean, changed: () -> Unit): View = ProjectsUi.rowOf(c).apply {
        val sw = PermissionCheck.swahili(c)
        val ink = if (onDark) Look.headInk else Look.brandText
        background = Look.box(c, 0, 12, ink)
        listOf("EN" to false, "SW" to true).forEach { (word, isSw) ->
            val on = sw == isSw
            addView(TextView(c).apply {
                text = word; gravity = Gravity.CENTER; typeface = Look.bold; textSize = 13f
                minWidth = dp(c, 44); minHeight = dp(c, 44)
                setTextColor(if (on) Look.meInk else ink)
                if (on) background = Look.box(c, Look.me, 12)
                contentDescription = if (isSw) "Kiswahili" else "English"
                isSelected = on
                setOnClickListener { if (!on) { PermissionCheck.setSwahili(c, isSw); changed() } }
            })
        }
        layoutParams = LinearLayout.LayoutParams(W, W)
    }

    // [P002] One permission: icon, name, why, and at the end On or its button (tap = null: name and reason only)
    fun row(c: Context, id: String, tap: (() -> Unit)?): View = ProjectsUi.rowOf(c).apply {
        val sw = PermissionCheck.swahili(c)
        val n = if (sw) 1 else 0
        val p = PermissionWords.PERMS.getValue(id)
        setPadding(0, dp(c, 10), 0, dp(c, 10))
        addView(tile(c, id, 38))
        addView(ProjectsUi.column(c).apply {
            addView(ProjectsUi.words(c, p.name[n], 0f, bold = true))
            addView(ProjectsUi.words(c, p.why[n], -2f, Look.sub))
        }, LinearLayout.LayoutParams(0, W, 1f).apply { leftMargin = dp(c, 12); rightMargin = dp(c, 10) })
        if (tap != null) {
            if (PermissionCheck.isOn(c, id)) addView(ProjectsUi.words(c, "✔ " + PermissionWords.ui("on", sw), -2f, Look.okText, true))
            else addView(ProjectsUi.action(c, PermissionWords.ui("turnOn", sw)) { tap() }.apply {
                contentDescription = PermissionWords.ui("turnOn", sw) + ": " + p.name[n]
            }, LinearLayout.LayoutParams(W, W))
        }
    }

    fun tile(c: Context, id: String, size: Int): View = android.widget.FrameLayout(c).apply {
        background = Look.box(c, Look.tint, size / 3, Look.stroke)
        val s = dp(c, size * 11 / 20)
        addView(ProjectsUi.icon(c, icon(id), Look.brandText), android.widget.FrameLayout.LayoutParams(s, s, Gravity.CENTER))
        layoutParams = LinearLayout.LayoutParams(dp(c, size), dp(c, size))
    }

    // [P003] The part in Settings
    fun fill(act: Activity, box: LinearLayout, changed: () -> Unit) {
        val sw = PermissionCheck.swahili(act)
        val off = PermissionCheck.off(act)
        val all = PermissionCheck.IDS.size
        val head = ProjectsUi.rowOf(act)
        head.addView(ProjectsUi.words(act, PermissionWords.ui("title", sw), 4f, bold = true, heading = true), LinearLayout.LayoutParams(0, W, 1f))
        head.addView(language(act, false, changed))
        box.addView(head)
        box.addView(ProjectsUi.words(act, PermissionWords.ui("listLine", sw), -1f, Look.sub), ProjectsUi.wide(dp(act, 6), dp(act, 10)))
        box.addView(ProjectsUi.words(act, if (off.isEmpty()) PermissionWords.ui("doneAll", sw)
            else PermissionWords.ui("doneSome", sw, "n" to all - off.size, "m" to all), 0f, if (off.isEmpty()) Look.okText else Look.ink, true))
        if (off.isNotEmpty()) box.addView(ProjectsUi.action(act, PermissionWords.ui("rest", sw, "n" to off.size)) { PermissionsActivity.openRest(act) },
            ProjectsUi.wide(dp(act, 10), dp(act, 4)))
        PermissionCheck.IDS.forEach { id ->
            box.addView(ProjectsUi.hair(act))
            box.addView(row(act, id) { PermissionsActivity.openOne(act, id) })
        }
    }

    // [P004] Where a feature needs a permission
    fun needCard(c: Context, id: String): View = ProjectsUi.column(c).apply {
        val sw = PermissionCheck.swahili(c)
        val p = PermissionWords.PERMS.getValue(id)
        val n = if (sw) 1 else 0
        background = Look.box(c, Look.warnBg, 14, Look.warnEdge)
        setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 14))
        addView(ProjectsUi.words(c, PermissionWords.ui("needHead", sw, "p" to p.name[n]), 0f, Look.warnText, true))
        addView(ProjectsUi.words(c, p.why[n], -1f, Look.warnText), ProjectsUi.wide(dp(c, 4), dp(c, 10)))
        addView(ProjectsUi.action(c, PermissionWords.ui("show", sw)) { PermissionsActivity.openOne(c, id) })
        layoutParams = ProjectsUi.wide(dp(c, 8), dp(c, 8))
    }
}
