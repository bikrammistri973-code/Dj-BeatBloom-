package com.bk.djapp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class VisualizerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bass = 0f
    private var mid = 0f
    private var high = 0f
    private var hue = 0f
    private var angle = 0f
    private var flash = 0f
    private var phase = 0f
    var mode = 0

    fun update(b: Float, m: Float, h: Float, beat: Boolean) {
        bass = bass * 0.6f + b * 0.4f
        mid = mid * 0.6f + m * 0.4f
        high = high * 0.6f + h * 0.4f
        if (beat) {
            hue = (hue + 40f + high * 80f) % 360f
            flash = 1f
        }
        postInvalidateOnAnimation()
    }

    fun nextMode() {
        mode = (mode + 1) % 4
        invalidate()
    }

    private fun color(offset: Float, alpha: Int = 255): Int {
        val c = Color.HSVToColor(floatArrayOf((hue + offset) % 360f, 0.9f, 1f))
        return Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2
        val cy = h / 2
        canvas.drawColor(Color.argb(255, (flash * 40).toInt(), 0, (flash * 25).toInt()))
        angle += 1.5f + bass * 8f
        phase += 0.05f + mid * 0.2f
        flash *= 0.88f
        when (mode) {
            0 -> drawSun(canvas, cx, cy)
            1 -> drawRose(canvas, cx, cy)
            2 -> drawDna(canvas, w, h)
            else -> drawLaser(canvas, cx)
        }
        postInvalidateOnAnimation()
    }

    private fun drawSun(c: Canvas, cx: Float, cy: Float) {
        val r = minOf(width, height) * (0.12f + bass * 0.12f)
        paint.style = Paint.Style.FILL
        paint.color = color(0f)
        c.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f + high * 14f
        for (i in 0 until 24) {
            val a = Math.toRadians(angle + i * 15.0)
            val len = r * (1.6f + mid * 2.5f + (if (i % 2 == 0) 0.6f else 0f))
            paint.color = color(i * 6f)
            c.drawLine(
                cx + (r * 1.2f) * cos(a).toFloat(), cy + (r * 1.2f) * sin(a).toFloat(),
                cx + len * cos(a).toFloat(), cy + len * sin(a).toFloat(), paint
            )
        }
    }

    private fun drawRose(c: Canvas, cx: Float, cy: Float) {
        paint.style = Paint.Style.FILL
        val maxR = minOf(width, height) * 0.42f
        for (ring in 4 downTo 1) {
            val petals = 6 + ring * 2
            val ringR = maxR * ring / 4f * (0.6f + bass * 0.5f)
            val dir = if (ring % 2 == 0) 1 else -1
            for (i in 0 until petals) {
                val a = Math.toRadians(angle * 0.3 * dir + i * 360.0 / petals)
                val px = cx + ringR * 0.6f * cos(a).toFloat()
                val py = cy + ringR * 0.6f * sin(a).toFloat()
                paint.color = color(ring * 30f + i * 5f, 190)
                c.drawOval(px - ringR * 0.35f, py - ringR * 0.18f, px + ringR * 0.35f, py + ringR * 0.18f, paint)
            }
        }
    }

    private fun drawDna(c: Canvas, w: Float, h: Float) {
        val steps = 32
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val y = h * 0.08f + t * h * 0.84f
            val amp = w * (0.18f + bass * 0.18f)
            val s = sin(phase + t * 9f)
            val x1 = w / 2 + amp * s
            val x2 = w / 2 - amp * s
            paint.strokeWidth = 3f
            paint.color = color(t * 120f, 120)
            paint.style = Paint.Style.STROKE
            c.drawLine(x1, y, x2, y, paint)
            paint.style = Paint.Style.FILL
            val rad = 10f + mid * 24f
            paint.color = color(t * 120f)
            c.drawCircle(x1, y, rad, paint)
            paint.color = color(t * 120f + 180f)
            c.drawCircle(x2, y, rad, paint)
        }
    }

    private fun drawLaser(c: Canvas, cx: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f + bass * 10f
        val beams = 14
        val bottom = height.toFloat()
        for (i in 0 until beams) {
            val a = Math.toRadians((angle * 0.6 + i * 360.0 / beams) % 360) + sin(phase + i) * 0.5
            val end = maxOf(width, height) * 1.2f
            paint.color = color(i * 25f, (120 + high * 135).toInt().coerceIn(0, 255))
            c.drawLine(cx, bottom, cx + end * cos(a).toFloat(), bottom - end * abs(sin(a)).toFloat(), paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = color(0f)
        c.drawCircle(cx, bottom, 30f + bass * 60f, paint)
    }
}
