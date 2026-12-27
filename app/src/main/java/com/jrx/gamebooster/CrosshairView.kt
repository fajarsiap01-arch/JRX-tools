package com.jrx.gamebooster

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/**
 * Draws a fixed reticle in the center of the overlay window. Size/opacity/color
 * come from CrosshairPrefs. This never reads another process's memory and never
 * moves on its own — it's a sticker on the glass, same idea as a phone-case
 * reticle sticker some players already use.
 */
class CrosshairView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    fun refresh() {
        val sizePx = (CrosshairPrefs.size(context) * resources.displayMetrics.density)
        val alpha = (CrosshairPrefs.opacity(context) * 255 / 100).coerceIn(0, 255)
        val color = CrosshairPrefs.color(context)
        paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        currentSize = sizePx
        invalidate()
    }

    private var currentSize = 24f

    init {
        refresh()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val half = currentSize / 2f
        val gap = currentSize / 6f
        // four short strokes instead of a full cross, so the center dot stays clear
        canvas.drawLine(cx - half, cy, cx - gap, cy, paint)
        canvas.drawLine(cx + gap, cy, cx + half, cy, paint)
        canvas.drawLine(cx, cy - half, cx, cy - gap, paint)
        canvas.drawLine(cx, cy + gap, cx, cy + half, paint)
        canvas.drawCircle(cx, cy, 2f, paint)
    }
}
