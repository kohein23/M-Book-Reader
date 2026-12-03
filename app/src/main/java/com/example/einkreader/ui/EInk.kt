package com.example.einkreader.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.Window
import com.example.einkreader.data.Prefs

object EInk {
    /** Pure ink black-ish (#1A1A1A). */
    val INK: Int = Color.parseColor("#1A1A1A")

    /** Matte paper (#F2F1ED) or warm frontlight (#F5E6C8). */
    fun paper(c: Context): Int =
        Color.parseColor(if (Prefs.warm(c)) "#F5E6C8" else "#F2F1ED")

    fun dp(c: Context, v: Float): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()
}

/** Simulated E-Ink refresh: 40ms black, 40ms white, then reveal the new content (80ms total). */
object EInkFlash {
    private val handler = Handler(Looper.getMainLooper())

    fun flash(a: Activity) {
        if (a.isFinishing) return
        flash(a.window, a)
    }

    /** Works for dialog windows too. */
    fun flash(w: Window, c: Context) {
        if (!Prefs.flash(c)) return
        val root = w.decorView as? ViewGroup ?: return
        val v = View(c).apply {
            setBackgroundColor(Color.BLACK)
            isClickable = true
        }
        root.addView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        handler.postDelayed({ v.setBackgroundColor(Color.WHITE) }, 40)
        handler.postDelayed({ root.removeView(v) }, 80)
    }
}
