package com.example.einkreader.ui

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.einkreader.R

/** Outlined icon + label + sub-label button. Inverts (black on white -> white on black) when pressed. */
class GridButton @JvmOverloads constructor(ctx: Context, attrs: AttributeSet? = null) : LinearLayout(ctx, attrs) {
    private val icon = ImageView(ctx)
    private val label = TextView(ctx)
    private val sub = TextView(ctx)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = ContextCompat.getDrawable(ctx, R.drawable.bg_button)
        isClickable = true
        isFocusable = true

        val csl = ctx.getColorStateList(R.color.text_on_button)
        icon.imageTintList = csl
        icon.isDuplicateParentStateEnabled = true
        addView(icon, LayoutParams(EInk.dp(ctx, 30f), EInk.dp(ctx, 30f)))

        label.apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(csl)
            isDuplicateParentStateEnabled = true
            setPadding(0, EInk.dp(ctx, 8f), 0, 0)
        }
        sub.apply {
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(csl)
            isDuplicateParentStateEnabled = true
        }
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(sub, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    fun bind(iconRes: Int, labelText: String, subText: String) {
        icon.setImageResource(iconRes)
        label.text = labelText
        sub.text = subText
    }
}
