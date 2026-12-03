package com.example.einkreader.ui

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.ListView

/** ListView with no drag/fling scrolling (those are smooth animations). Use the page buttons instead. */
class EInkListView @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : ListView(ctx, attrs) {
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_MOVE) return true
        return super.onTouchEvent(ev)
    }
}
