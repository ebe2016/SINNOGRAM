/*
 * File: NavBarView.kt
 * Purpose: SIN-A08 – the bottom bar of the new look: five places on a raised slab with the round Quick actions button.
 * What it does: Draws the slab with a pressed-in dish in the middle, the sphere that sits in it, and Home, Chats, Projects and
 *               Tools as small raised keys. The place you are in has a bright blue key, pressed in, with a bar under its name (B02). The Chats key carries the number of people
 *               waiting. Every key is at least 48 dp and is spoken by TalkBack. Same bar in the app and the full-height panel.
 *               B02: white clouds and soft shadows drift round the sphere behind the plus, so it turns like a globe. It stands still
 *               when the phone saves battery or animations are off.
 * Created: 2026-12-24 (A099)
 */
package tz.sinnovate.messenger

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
        slab.shader = LinearGradient(0f, top, 0f, top + slabDp * d, intArrayOf(c(0xFFFFFFFF, 0xFF4A5D72), c(0xFFF3F7FB, 0xFF3B4D61), c(0xFFDCE7F2, 0xFF2E3F51)),
            floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        dish.shader = LinearGradient(0f, top, 0f, top + 48 * d, c(0xFFD3E1F0, 0xFF24323F), c(0xFFF6FAFE, 0xFF42566B), Shader.TileMode.CLAMP)
        rim.color = c(0xFFFFFFFF, 0xFF6A7F95)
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
            addView(Globe(context), LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            addView(ImageView(context).apply { setImageResource(NavShell.icon(NavShell.ACTIONS)); setColorFilter(Color.WHITE) }, LayoutParams(dp(28), dp(28), Gravity.CENTER))
        }
        addView(ball, LayoutParams(dp(62), dp(62), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(2) })
        contentDescription = NavShell.label(NavShell.ACTIONS)
        isFocusable = true
        InfoMode.mark(this, "nav_actions")
        setOnClickListener { onTap(NavShell.ACTIONS) }
    }

    // [P001] B02: white clouds and soft shadows that drift round the ball like a turning globe. Each one is placed by its
    // angle on the ball: narrow at the edge, wide in the middle, gone at the back. The plus stays still on top.
    private class Globe(ctx: Context) : View(ctx) {
        private class Spot(val angle: Float, val y: Float, val wide: Float, val high: Float, val strength: Int, val cloud: Boolean)
        private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(0f, 0f, 1f, intArrayOf(0xFFFFFFFF.toInt(), 0x8CFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP) }
        private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(0f, 0f, 1f, 0xFF062A57.toInt(), 0x00062A57, Shader.TileMode.CLAMP) }
        private val ball = Path()
        private var turn = 0f
        private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = TURN_MS; repeatCount = ValueAnimator.INFINITE; interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { turn = it.animatedValue as Float; invalidate() }
        }
        init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

        override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { ball.reset(); ball.addCircle(w / 2f, h / 2f, w * .475f, Path.Direction.CW) }

        override fun onDraw(c: Canvas) {
            val r = width / 2f
            c.save(); c.clipPath(ball); c.translate(r, r)
            SPOTS.forEach { s ->
                val a = Math.toRadians((s.angle + turn).toDouble())
                val front = kotlin.math.cos(a).toFloat()
                if (front > .04f) {
                    val x = kotlin.math.sin(a).toFloat() * kotlin.math.sqrt(1f - s.y * s.y) * .95f
                    val paint = if (s.cloud) white else shade
                    paint.alpha = (s.strength * minOf(1f, front * 1.7f)).toInt()
                    c.save(); c.translate(x * r, s.y * r); c.scale(s.wide * r * maxOf(.25f, front), s.high * r)
                    c.drawCircle(0f, 0f, 1f, paint); c.restore()
                }
            }
            c.restore()
        }

        // the bar is redrawn often; the ball goes on from where it was
        override fun onVisibilityAggregated(visible: Boolean) {
            super.onVisibilityAggregated(visible)
            if (visible && ValueAnimator.areAnimatorsEnabled()) {
                if (!spin.isStarted) { spin.start(); spin.currentPlayTime = android.os.SystemClock.uptimeMillis() % TURN_MS }
            } else spin.cancel()
        }

        override fun onDetachedFromWindow() { spin.cancel(); super.onDetachedFromWindow() }

        private companion object {
            const val TURN_MS = 9000L
            // Few and thin at the height of the plus, so the white plus is always easy to see
            val SPOTS = listOf(
                Spot(30f, -.10f, .55f, .60f, 120, false), Spot(150f, .25f, .60f, .55f, 130, false), Spot(270f, -.05f, .55f, .60f, 120, false),
                Spot(0f, -.58f, .52f, .15f, 235, true), Spot(28f, -.46f, .34f, .11f, 190, true), Spot(110f, -.66f, .46f, .13f, 225, true),
                Spot(135f, -.50f, .30f, .10f, 170, true), Spot(225f, -.55f, .55f, .16f, 235, true), Spot(300f, -.70f, .36f, .10f, 190, true),
                Spot(60f, .56f, .50f, .13f, 210, true), Spot(85f, .68f, .34f, .09f, 170, true), Spot(180f, .60f, .48f, .13f, 205, true),
                Spot(250f, .50f, .34f, .10f, 165, true), Spot(320f, .64f, .46f, .12f, 200, true), Spot(200f, .02f, .26f, .06f, 70, true))
        }
    }

    private fun key(item: String, on: Boolean, waiting: Int, onTap: (String) -> Unit): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, dp(RISE_DP + 5), 0, 0)
        // B02: a real raised key – a side below, a lit face on top. The place you are in is a bright blue key that is
        // pressed in a little, with a bar under its name, so it is seen without colour too.
        val face = when {
            on && Look.dark -> intArrayOf(0xFF6FAEF2.toInt(), 0xFF2E78CB.toInt())
            on -> intArrayOf(0xFF4F97E4.toInt(), 0xFF1C66BE.toInt())
            Look.dark -> intArrayOf(0xFF7A8FA5.toInt(), 0xFF566B82.toInt())
            else -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFDFEAF5.toInt())
        }
        val side = when { on -> 0xFF0E4482.toInt(); Look.dark -> 0xFF1F2C39.toInt(); else -> 0xFF9FB6CD.toInt() }
        val deep = dp(if (on) 2 else 5)
        val cap = FrameLayout(context).apply {
            background = android.graphics.drawable.LayerDrawable(arrayOf(
                GradientDrawable().apply { setColor(side); cornerRadius = 12 * d },
                GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, face).apply {
                    cornerRadius = 12 * d
                    setStroke(maxOf(1, dp(1)), if (on) 0x80FFFFFF.toInt() else if (Look.dark) 0x59FFFFFF else 0xFFFFFFFF.toInt())
                })).apply { setLayerInset(1, 0, 0, 0, deep) }
            elevation = (if (on) 1 else 4) * d
            addView(ImageView(context).apply {
                setImageResource(NavShell.icon(item))
                setColorFilter(if (on || Look.dark) Color.WHITE else 0xFF3D4F62.toInt())
            }, LayoutParams(dp(24), dp(24), Gravity.CENTER_HORIZONTAL or Gravity.TOP).apply { topMargin = (dp(37) - deep - dp(24)) / 2 })
        }
        val badge = if (item == NavShell.INBOX) NavShell.inboxBadge(waiting) else ""
        val box = FrameLayout(context).apply { clipChildren = false; clipToPadding = false }
        box.addView(cap, LayoutParams(dp(52), dp(37), Gravity.CENTER).apply { if (on) topMargin = dp(2) })
        if (badge.isNotEmpty()) box.addView(TextView(context).apply {
            text = badge; gravity = Gravity.CENTER; typeface = Look.bold
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f); setTextColor(Look.ON_ACCENT); setPadding(dp(4), 0, dp(4), 0); minWidth = dp(17)
            background = Look.box(context, Look.ACCENT, 9); elevation = 5 * d
        }, LayoutParams(LayoutParams.WRAP_CONTENT, dp(17), Gravity.TOP or Gravity.END))
        addView(box, LinearLayout.LayoutParams(dp(62), dp(42)))
        addView(TextView(context).apply {
            text = NavShell.label(item); maxLines = if (largeLabels) 2 else 1; ellipsize = android.text.TextUtils.TruncateAt.END; gravity = Gravity.CENTER; typeface = Look.heading
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setTextColor(if (Look.dark) (if (on) Color.WHITE else 0xFFDCE6F0.toInt()) else if (on) Look.brandText else 0xFF4A5B6D.toInt())
        })
        if (on) addView(View(context).apply { background = Look.box(context, if (Look.dark) Color.WHITE else Look.fill, 2) },
            LinearLayout.LayoutParams(dp(26), dp(3)).apply { topMargin = dp(1) })
        contentDescription = NavShell.label(item) + (if (badge.isNotEmpty()) ", $badge waiting" else "")
        isSelected = on
        isFocusable = true
        InfoMode.mark(this, when (item) { NavShell.HOME -> "nav_home"; NavShell.INBOX -> "nav_inbox"; NavShell.PROJECTS -> "nav_projects"; else -> "nav_tools" })
        setOnClickListener { onTap(item) }
    }
}
