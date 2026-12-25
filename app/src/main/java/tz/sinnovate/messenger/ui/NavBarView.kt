/*
 * File: NavBarView.kt
 * Purpose: The bottom bar of the agreed look (SIN-A07.03): five places, with the round Quick actions button in the middle.
 * What it does: Draws a light, flat bar with a thin line on top. The place you are in has a pale blue shape behind its icon and
 *               blue words. Quick actions is a plain blue round button with a white ring and a plus: no ball and nothing that
 *               moves (that belongs to the SVT app). The Chats key carries the number of people waiting. Every key is at least
 *               48 dp and is spoken by TalkBack. Same bar in the app and the full-height panel.
 * Created: 2026-12-24 (A099)
 * Changed: 2026-12-25 (B03) the design Ismail agreed, light V1 and dark V1, in place of the raised keys and the ball of B02
 */
package tz.sinnovate.messenger

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class NavBarView(ctx: Context) : FrameLayout(ctx) {
    companion object { const val RISE_DP = 22; const val SLAB_DP = 72 }

    private val d = ctx.resources.displayMetrics.density
    private val largeLabels = ctx.resources.configuration.fontScale > 1.2f
    // Allow two lines and enough vertical room at larger system text sizes.
    private val slabDp = SLAB_DP + if (largeLabels)
        kotlin.math.ceil(24 * ctx.resources.configuration.fontScale).toInt() else 0
    private fun dp(v: Number) = (v.toFloat() * d).toInt()
    private val row = LinearLayout(ctx).apply { gravity = Gravity.TOP }
    private val slab = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        setWillNotDraw(false)
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, dp(RISE_DP + slabDp)))
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val top = RISE_DP * d
        fun c(l: Long, n: Long) = (if (Look.dark) n else l).toInt()
        slab.shader = LinearGradient(0f, top, 0f, top + slabDp * d, c(0xFFFFFFFF, 0xFF1B2632), c(0xFFDFEBF7, 0xFF131C26), Shader.TileMode.CLAMP)
        rim.color = c(0xFFC3D3E4, 0xFF2E3E4F)
    }

    override fun onDraw(canvas: Canvas) {
        val top = RISE_DP * d
        canvas.drawRect(0f, top, width.toFloat(), height.toFloat(), slab)
        canvas.drawRect(0f, top, width.toFloat(), top + maxOf(1f, d), rim)
    }

    fun paint(selected: String, waiting: Int, onTap: (String) -> Unit) {
        row.removeAllViews()
        NavShell.BAR.forEach { item -> row.addView(if (item == NavShell.ACTIONS) actions(onTap) else key(item, item == selected, waiting, onTap),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)) }
    }

    private fun words(item: String, on: Boolean) = TextView(context).apply {
        text = NavShell.label(item); maxLines = if (largeLabels) 2 else 1; ellipsize = android.text.TextUtils.TruncateAt.END; gravity = Gravity.CENTER
        typeface = if (on) Look.bold else Look.regular
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        setTextColor(if (on) Look.brandText else Look.sub)
    }

    // [P001] Quick actions: a plain blue round button with a white ring, half above the bar
    private fun actions(onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false; clipToPadding = false
        addView(FrameLayout(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF1D6BC4.toInt(), 0xFF10417F.toInt())).apply {
                shape = GradientDrawable.OVAL; setStroke(dp(4), if (Look.dark) 0xFFE3EAF2.toInt() else Color.WHITE) }
            elevation = 5 * d
            addView(ImageView(context).apply { setImageResource(NavShell.icon(NavShell.ACTIONS)); setColorFilter(Color.WHITE) }, LayoutParams(dp(28), dp(28), Gravity.CENTER))
        }, LinearLayout.LayoutParams(dp(60), dp(60)).apply { topMargin = dp(4) })
        addView(words(NavShell.ACTIONS, false).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(3) })
        contentDescription = NavShell.label(NavShell.ACTIONS)
        isFocusable = true
        InfoMode.mark(this, "nav_actions")
        setOnClickListener { onTap(NavShell.ACTIONS) }
    }

    // [P002] One place: its icon, with a pale blue shape behind the one you are in, and its name
    private fun key(item: String, on: Boolean, waiting: Int, onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, dp(RISE_DP + 9), 0, 0)
        val badge = if (item == NavShell.INBOX) NavShell.inboxBadge(waiting) else ""
        val box = FrameLayout(context)
        box.addView(ImageView(context).apply {
            setImageResource(NavShell.icon(item)); setColorFilter(if (on) Look.brandText else Look.sub); setPadding(0, dp(4), 0, dp(4))
            if (on) background = Look.box(context, if (Look.dark) Look.tint else 0xFFDCEBFA.toInt(), 16)
        }, LayoutParams(dp(56), dp(32), Gravity.CENTER))
        if (badge.isNotEmpty()) box.addView(TextView(context).apply {
            text = badge; gravity = Gravity.CENTER; typeface = Look.bold
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f); setTextColor(Look.ON_ACCENT); setPadding(dp(4), 0, dp(4), 0); minWidth = dp(17)
            background = Look.box(context, Look.ACCENT, 9)
        }, LayoutParams(LayoutParams.WRAP_CONTENT, dp(17), Gravity.TOP or Gravity.END))
        addView(box, LinearLayout.LayoutParams(dp(62), dp(34)))
        addView(words(item, on))
        contentDescription = NavShell.label(item) + (if (badge.isNotEmpty()) ", $badge waiting" else "")
        isSelected = on
        isFocusable = true
        InfoMode.mark(this, when (item) { NavShell.HOME -> "nav_home"; NavShell.INBOX -> "nav_inbox"; NavShell.PROJECTS -> "nav_projects"; else -> "nav_tools" })
        setOnClickListener { onTap(item) }
    }
}
