package com.example.einkreader.ui

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/**
 * Splits text into fixed pages that exactly fill the available width/height.
 * Uses StaticLayout so Myanmar (and other complex scripts) are shaped and wrapped correctly.
 */
class Paginator(
    private val text: String,
    private val paint: TextPaint,
    private val width: Int,
    private val height: Int,
    private val spacing: Float
) {
    companion object {
        fun buildLayout(t: CharSequence, p: TextPaint, w: Int, spacing: Float): StaticLayout =
            StaticLayout.Builder.obtain(t, 0, t.length, p, w)
                .setLineSpacing(0f, spacing)
                .setIncludePad(false)
                .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build()
    }

    /** Returns the start offset of every page, or null if cancelled. */
    fun run(cancelled: () -> Boolean): IntArray? {
        val n = text.length
        val starts = ArrayList<Int>()
        var pos = 0
        var window = 1500
        while (true) {
            while (pos < n && (text[pos] == '\n' || text[pos] == ' ')) pos++
            if (pos >= n) break
            if (cancelled()) return null
            starts.add(pos)
            var end = pos
            while (true) {
                val limit = minOf(n, pos + window)
                val layout = buildLayout(text.substring(pos, limit), paint, width, spacing)
                var fit = layout.lineCount
                for (i in 0 until layout.lineCount) {
                    if (layout.getLineBottom(i) > height) { fit = i; break }
                }
                if (fit < layout.lineCount) {
                    end = pos + layout.getLineEnd(maxOf(fit, 1) - 1)
                    break
                }
                if (limit == n) { end = n; break }
                window *= 2
            }
            if (end <= pos) end = minOf(n, pos + 1)
            window = maxOf(800, (end - pos) * 2)
            pos = end
        }
        return starts.toIntArray()
    }
}
