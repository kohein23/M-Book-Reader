package com.example.einkreader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Monochrome battery icon with a real fill level. */
class BatteryView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    var level: Int = 100
        set(v) { field = v.coerceIn(0, 100); invalidate() }

    private val stroke = EInk.dp(ctx, 1.5f).toFloat()
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = EInk.INK; style = Paint.Style.STROKE; strokeWidth = stroke
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EInk.INK; style = Paint.Style.FILL }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(
            resolveSize(EInk.dp(context, 26f), w),
            resolveSize(EInk.dp(context, 14f), h)
        )
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val nub = w * 0.09f
        val body = RectF(stroke / 2, stroke / 2, w - nub - stroke / 2, h - stroke / 2)
        c.drawRect(body, line)
        c.drawRect(w - nub, h * 0.32f, w, h * 0.68f, fill)
        val pad = stroke * 1.6f
        val inner = RectF(body.left + pad, body.top + pad, body.right - pad, body.bottom - pad)
        inner.right = inner.left + inner.width() * level / 100f
        if (inner.width() > 0f) c.drawRect(inner, fill)
    }
}
