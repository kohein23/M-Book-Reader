package com.example.einkreader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.ceil

/** Crisp segmented progress bar (20 outlined blocks, filled = read). */
class SegmentedProgressBar @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    var segments = 20
    var progress: Int = 0
        set(v) { field = v.coerceIn(0, 100); invalidate() }

    private val stroke = EInk.dp(ctx, 1.5f).toFloat()
    private val gap = EInk.dp(ctx, 2f).toFloat()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = EInk.INK; style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = EInk.INK; style = Paint.Style.STROKE; strokeWidth = stroke
    }

    override fun onDraw(c: Canvas) {
        val n = segments
        val segW = (width - gap * (n - 1)) / n
        val filled = ceil(progress * n / 100.0).toInt()
        val r = RectF()
        for (i in 0 until n) {
            val l = i * (segW + gap)
            if (i < filled) {
                r.set(l, 0f, l + segW, height.toFloat())
                c.drawRect(r, fill)
            } else {
                r.set(l + stroke / 2, stroke / 2, l + segW - stroke / 2, height - stroke / 2)
                c.drawRect(r, line)
            }
        }
    }
}
