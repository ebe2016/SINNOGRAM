/*
 * File: NavBarView.kt
 * Purpose: SIN-A08 – the bottom bar of the new look: five places on a raised slab with the round Quick actions button.
 * What it does: Draws the slab with a pressed-in dish in the middle, the sphere that sits in it, and Home, Chats, Projects and
 *               Tools as small raised keys. The place you are in has a blue key. The Chats key carries the number of people
 *               waiting. Every key is at least 48 dp and is spoken by TalkBack. Same bar in the app and the full-height panel.
 * Created: 2026-12-24 (A099)
 */
package tz.sinnovate.messenger

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
    private val dish = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2 * d }
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    init {
        setWillNotDraw(false)
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, dp(RISE_DP + slabDp)))
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        val top = RISE_DP * d
        val dark = Look.dark
        fun c(l: Long, n: Long) = (if (dark) n else l).toInt()
        slab.shader = LinearGradient(0f, top, 0f, top + slabDp * d, intArrayOf(c(0xFFFFFFFF, 0xFF2B3B4C), c(0xFFEDF3FA, 0xFF1C2937), c(0xFFBFD2E6, 0xFF0C141C)),
            floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        dish.shader = LinearGradient(0f, top, 0f, top + 48 * d, c(0xFFD3E1F0, 0xFF0A1118), c(0xFFF6FAFE, 0xFF1A2632), Shader.TileMode.CLAMP)
        rim.color = c(0xFFFFFFFF, 0xFF46596D)
        shade.shader = LinearGradient(0f, top - 10 * d, 0f, top, Color.TRANSPARENT, c(0x260C3E7A, 0x66000000), Shader.TileMode.CLAMP)
        // the dish: a round hollow under the sphere
        val x = w / 2f
        path.reset()
        path.moveTo(x - 49 * d, top)
        path.cubicTo(x - 41 * d, top, x - 38 * d, top + 4 * d, x - 37 * d, top + 11 * d)
        path.arcTo(RectF(x - 37 * d, top - 26 * d, x + 37 * d, top + 48 * d), 180f, -180f)
        path.cubicTo(x + 38 * d, top + 4 * d, x + 41 * d, top, x + 49 * d, top)
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        val top = RISE_DP * d
        canvas.drawRect(0f, top - 10 * d, width.toFloat(), top, shade)
        canvas.drawRect(0f, top, width.toFloat(), height.toFloat(), slab)
        canvas.drawLine(0f, top + d, width / 2f - 49 * d, top + d, rim)
        canvas.drawLine(width / 2f + 49 * d, top + d, width.toFloat(), top + d, rim)
        canvas.drawPath(path, dish)
    }

    fun paint(selected: String, waiting: Int, onTap: (String) -> Unit) {
        row.removeAllViews()
        NavShell.BAR.forEach { item -> row.addView(if (item == NavShell.ACTIONS) sphere(onTap) else key(item, item == selected, waiting, onTap),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)) }
    }

    private fun sphere(onTap: (String) -> Unit): View = FrameLayout(context).apply {
        val ball = FrameLayout(context).apply {
            addView(ImageView(context).apply { setImageResource(R.drawable.nav_sphere) }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            addView(ImageView(context).apply { setImageResource(NavShell.icon(NavShell.ACTIONS)); setColorFilter(Color.WHITE) }, LayoutParams(dp(28), dp(28), Gravity.CENTER))
        }
        addView(ball, LayoutParams(dp(62), dp(62), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(2) })
        contentDescription = NavShell.label(NavShell.ACTIONS)
        isFocusable = true
        InfoMode.mark(this, "nav_actions")
        setOnClickListener { onTap(NavShell.ACTIONS) }
    }

    private fun key(item: String, on: Boolean, waiting: Int, onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, dp(RISE_DP + 9), 0, 0)
        val colors = when {
            on -> intArrayOf(0xFF4A8FDC.toInt(), 0xFF1558A8.toInt(), 0xFF0B3A6B.toInt())
            Look.dark -> intArrayOf(0xFF33475C.toInt(), 0xFF1D2B3A.toInt())
            else -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFDCE8F4.toInt())
        }
        val cap = FrameLayout(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors).apply {
                cornerRadius = 12 * d
                setStroke(maxOf(1, dp(1)), if (on) 0x66FFFFFF else if (Look.dark) 0x33FFFFFF else 0xFFFFFFFF.toInt())
            }
            elevation = 3 * d
            addView(ImageView(context).apply {
                setImageResource(NavShell.icon(item))
                setColorFilter(if (on) Color.WHITE else if (Look.dark) 0xFFD5E0EB.toInt() else 0xFF55677A.toInt())
            }, LayoutParams(dp(24), dp(24), Gravity.CENTER))
        }
        val badge = if (item == NavShell.INBOX) NavShell.inboxBadge(waiting) else ""
        val box = FrameLayout(context).apply { clipChildren = false; clipToPadding = false }
        box.addView(cap, LayoutParams(dp(48), dp(32), Gravity.CENTER))
        if (badge.isNotEmpty()) box.addView(TextView(context).apply {
            text = badge; gravity = Gravity.CENTER; typeface = Look.bold
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f); setTextColor(Look.ON_ACCENT); setPadding(dp(4), 0, dp(4), 0); minWidth = dp(17)
            background = Look.box(context, Look.ACCENT, 9); elevation = 5 * d
        }, LayoutParams(LayoutParams.WRAP_CONTENT, dp(17), Gravity.TOP or Gravity.END))
        addView(box, LinearLayout.LayoutParams(dp(60), dp(38)))
        addView(TextView(context).apply {
            text = NavShell.label(item); maxLines = if (largeLabels) 2 else 1; ellipsize = android.text.TextUtils.TruncateAt.END; gravity = Gravity.CENTER; typeface = Look.heading
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(if (on) Look.brandText else if (Look.dark) 0xFFB4C3D2.toInt() else 0xFF55677A.toInt())
        })
        contentDescription = NavShell.label(item) + (if (badge.isNotEmpty()) ", $badge waiting" else "")
        isSelected = on
        isFocusable = true
        InfoMode.mark(this, when (item) { NavShell.HOME -> "nav_home"; NavShell.INBOX -> "nav_inbox"; NavShell.PROJECTS -> "nav_projects"; else -> "nav_tools" })
        setOnClickListener { onTap(item) }
    }
}
