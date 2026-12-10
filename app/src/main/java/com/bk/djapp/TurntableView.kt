package com.bk.djapp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class TurntableView(context: Context, private val accent: Int) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rotation = 0f
    private var glow = 0f
    private var spinning = false
    private var speed = 1f
    private var lastTouchAngle = 0f
    private var hue = 0f

    var onScratch: ((Float) -> Unit)? = null

    fun setSpinning(on: Boolean) {
        spinning = on
        invalidate()
    }

    fun setSpeed(s: Float) {
        speed = s
    }

    fun pulse(strength: Float) {
        glow = strength.coerceIn(0f, 1f)
        hue = (hue + 25f) % 360f
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        val a = Math.toDegrees(atan2((e.y - cy).toDouble(), (e.x - cx).toDouble())).toFloat()
        when (e.action) {
            MotionEvent.ACTION_DOWN -> lastTouchAngle = a
            MotionEvent.ACTION_MOVE -> {
                var d = a - lastTouchAngle
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                rotation += d
                lastTouchAngle = a
                onScratch?.invoke(d)
                invalidate()
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val r = size * 0.46f

        if (spinning) rotation += 3f * speed
        glow *= 0.9f

        // glowing outer ring
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f + glow * 18f
        val ring = Color.HSVToColor(floatArrayOf((hue + 0f) % 360f, 0.9f, 1f))
        paint.color = if (glow > 0.05f) ring else accent
        canvas.drawCircle(cx, cy, r, paint)

        // vinyl body
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FF111111")
        canvas.drawCircle(cx, cy, r - 8f, paint)

        // grooves
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.parseColor("#FF2A2A2A")
        var gr = r * 0.35f
        while (gr < r - 14f) {
            canvas.drawCircle(cx, cy, gr, paint)
            gr += 9f
        }

        // rotating colored sectors
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        val rect = RectF(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f)
        paint.style = Paint.Style.FILL
        for (i in 0 until 4) {
            val c = Color.HSVToColor(floatArrayOf((hue + i * 90f) % 360f, 0.8f, 0.9f))
            paint.color = Color.argb(150, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawArc(rect, i * 90f + 10f, 70f, true, paint)
        }
        // marker line so the spin is visible
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = Color.WHITE
        canvas.drawLine(cx, cy, cx + r * 0.9f, cy, paint)
        canvas.restore()

        // center label
        paint.style = Paint.Style.FILL
        paint.color = accent
        canvas.drawCircle(cx, cy, r * 0.18f, paint)
        paint.color = Color.BLACK
        canvas.drawCircle(cx, cy, r * 0.04f, paint)

        // tonearm
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f
        paint.color = Color.LTGRAY
        val ax = cx + r * 1.0f * cos(Math.toRadians(-40.0)).toFloat()
        val ay = cy + r * 1.0f * sin(Math.toRadians(-40.0)).toFloat()
        canvas.drawLine(width - 12f, 12f, ax, ay, paint)

        if (spinning || glow > 0.02f) postInvalidateOnAnimation()
    }
}
