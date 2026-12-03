package com.example.einkreader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** Draws exactly one page of text. No scrolling; taps are mapped to PREV / MENU / NEXT zones. */
class PageView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    enum class Zone { PREV, MENU, NEXT }

    var onTap: ((Zone) -> Unit)? = null
    var onSized: ((Int, Int) -> Unit)? = null

    private var paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = EInk.INK; textSize = 48f }
    private var spacing = 1.3f
    private var text = ""
    private var layout: StaticLayout? = null

    private fun contentW() = width - paddingLeft - paddingRight
    private fun contentH() = height - paddingTop - paddingBottom

    fun applyStyle(p: TextPaint, s: Float) {
        paint = p; spacing = s; layout = null; invalidate()
    }

    fun setPageText(t: String) {
        text = t; layout = null; invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        layout = null
        if (contentW() > 0 && contentH() > 0) onSized?.invoke(contentW(), contentH())
    }

    override fun onDraw(canvas: Canvas) {
        val w = contentW()
        if (w <= 0 || text.isEmpty()) return
        var l = layout
        if (l == null) {
            l = Paginator.buildLayout(text, paint, w, spacing)
            layout = l
        }
        canvas.save()
        canvas.translate(paddingLeft.toFloat(), paddingTop.toFloat())
        l.draw(canvas)
        canvas.restore()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                val x = e.x / width.coerceAtLeast(1)
                onTap?.invoke(if (x < 0.35f) Zone.PREV else if (x > 0.65f) Zone.NEXT else Zone.MENU)
                performClick()
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}
