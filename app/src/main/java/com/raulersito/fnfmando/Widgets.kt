package com.raulersito.fnfmando

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

fun padButton(
    ctx: Context, label: String, color: Int, textSp: Float,
    onDown: () -> Unit, onUp: () -> Unit
): Button {
    val b = Button(ctx)
    b.text = label
    b.isAllCaps = false
    b.minHeight = 0
    b.minWidth = 0
    b.setPadding(0, 0, 0, 0)
    b.setTextColor(Color.WHITE)
    b.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
    b.setTypeface(Typeface.DEFAULT_BOLD)
    val bg = GradientDrawable()
    bg.cornerRadius = ctx.dp(18).toFloat()
    bg.setColor((color and 0x00FFFFFF) or 0x55000000)
    bg.setStroke(ctx.dp(3), color)
    b.background = bg
    b.alpha = 0.85f
    b.setOnTouchListener { v, ev ->
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.alpha = 1f
                bg.setColor((color and 0x00FFFFFF) or 0xAA000000.toInt())
                onDown()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.alpha = 0.85f
                bg.setColor((color and 0x00FFFFFF) or 0x55000000)
                onUp()
            }
        }
        true
    }
    return b
}

/** Volante circular: se gira con el dedo y vuelve solo al centro al soltar. */
class WheelView(ctx: Context, private val onSteer: (Float) -> Unit) : View(ctx) {
    private var angle = 0f
    private var last = 0f
    private var anim: ValueAnimator? = null
    private val maxDeg = 120f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun touchAngle(e: MotionEvent): Float =
        Math.toDegrees(atan2((e.y - height / 2f).toDouble(), (e.x - width / 2f).toDouble())).toFloat()

    private fun setAngle(a: Float) {
        angle = a
        onSteer((a / 90f).coerceIn(-1f, 1f))
        invalidate()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                anim?.cancel()
                last = touchAngle(e)
            }
            MotionEvent.ACTION_MOVE -> {
                val a = touchAngle(e)
                var d = a - last
                while (d > 180f) d -= 360f
                while (d < -180f) d += 360f
                last = a
                setAngle((angle + d).coerceIn(-maxDeg, maxDeg))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val va = ValueAnimator.ofFloat(angle, 0f)
                va.duration = 150
                va.addUpdateListener { setAngle(it.animatedValue as Float) }
                anim = va
                va.start()
            }
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - context.dp(6)
        c.save()
        c.rotate(angle, cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = 0x33FFFFFF
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = context.dp(12).toFloat()
        paint.color = Color.parseColor("#00FFFF")
        c.drawCircle(cx, cy, r - context.dp(6), paint)
        paint.strokeWidth = context.dp(8).toFloat()
        paint.color = Color.WHITE
        c.drawLine(cx - r, cy, cx + r, cy, paint)
        c.drawLine(cx, cy, cx, cy + r, paint)
        paint.color = Color.parseColor("#F9393F")
        c.drawLine(cx, cy, cx, cy - r, paint)
        c.restore()
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#F9393F")
        c.drawCircle(cx, cy - r - context.dp(2), context.dp(4).toFloat(), paint)
        paint.color = Color.WHITE
        c.drawCircle(cx, cy, context.dp(14).toFloat(), paint)
    }
}

/** Joystick analogico: entrega x,y entre -1 y 1 (abajo = positivo). */
class StickView(ctx: Context, private val color: Int, private val onMove: (Float, Float) -> Unit) : View(ctx) {
    private var kx = 0f
    private var ky = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val travel = min(width, height) / 2f * 0.65f
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                var dx = (e.x - width / 2f) / travel
                var dy = (e.y - height / 2f) / travel
                val m = hypot(dx, dy)
                if (m > 1f) { dx /= m; dy /= m }
                kx = dx
                ky = dy
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                kx = 0f
                ky = 0f
            }
            else -> return true
        }
        onMove(kx, ky)
        invalidate()
        return true
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - context.dp(4)
        paint.style = Paint.Style.FILL
        paint.color = (color and 0x00FFFFFF) or 0x33000000
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = context.dp(3).toFloat()
        paint.color = color
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.FILL
        paint.color = (color and 0x00FFFFFF) or 0xCC000000.toInt()
        c.drawCircle(cx + kx * r * 0.65f, cy + ky * r * 0.65f, r * 0.35f, paint)
    }
}
