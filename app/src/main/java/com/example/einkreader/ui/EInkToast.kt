package com.example.einkreader.ui

import android.app.Activity
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.einkreader.R

/** Replacement for Toast: appears and disappears instantly (system toasts fade). */
object EInkToast {
    private val handler = Handler(Looper.getMainLooper())

    fun show(a: Activity, msg: String) {
        val root = a.window.decorView as? ViewGroup ?: return
        val tv = TextView(a).apply {
            text = msg
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(EInk.INK)
            background = ContextCompat.getDrawable(a, R.drawable.bg_box_solid)
            setPadding(EInk.dp(a, 16f), EInk.dp(a, 10f), EInk.dp(a, 16f), EInk.dp(a, 10f))
        }
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply { bottomMargin = EInk.dp(a, 96f) }
        root.addView(tv, lp)
        handler.postDelayed({ root.removeView(tv) }, 2200)
    }
}
