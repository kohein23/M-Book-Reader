package com.example.einkreader.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.einkreader.R
import com.example.einkreader.data.Prefs

/** Square, bordered, monochrome dialogs built in code. */
object Dialogs {
    private fun dp(a: Activity, v: Float) = EInk.dp(a, v)

    private fun rowLp(a: Activity, top: Int = 8) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(a, top.toFloat()) }

    private fun button(a: Activity, label: String, onClick: () -> Unit): TextView =
        TextView(a).apply {
            text = label.uppercase()
            gravity = Gravity.CENTER
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(a.getColorStateList(R.color.text_on_button))
            background = ContextCompat.getDrawable(a, R.drawable.bg_button)
            minHeight = dp(a, 48f)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun show(a: Activity, title: String, build: (LinearLayout, () -> Unit) -> Unit) {
        val box = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(a, 18f), dp(a, 16f), dp(a, 18f), dp(a, 18f))
            background = ContextCompat.getDrawable(a, R.drawable.bg_box_solid)
        }
        box.addView(TextView(a).apply {
            text = title.uppercase()
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.12f
            setTextColor(EInk.INK)
        })
        val d = AlertDialog.Builder(a).setView(box).create()
        build(box) { d.dismiss() }
        d.show()
        d.window?.let { w ->
            if (Prefs.immersive(a)) {
                val c = androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        d.window?.let { EInkFlash.flash(it, a) }
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0f)
            setWindowAnimations(0)
            setLayout(minOf((a.resources.displayMetrics.widthPixels * 0.88f).toInt(), dp(a, 480f)), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    fun menu(a: Activity, title: String, items: List<Pair<String, () -> Unit>>) =
        show(a, title) { box, dismiss ->
            items.forEach { (label, action) ->
                box.addView(button(a, label) { dismiss(); action() }, rowLp(a))
            }
            box.addView(button(a, "Close") { dismiss() }, rowLp(a, 14))
        }

    fun confirm(a: Activity, title: String, message: String, onYes: () -> Unit) =
        show(a, title) { box, dismiss ->
            box.addView(TextView(a).apply {
                text = message
                textSize = 15f
                setTextColor(EInk.INK)
                setPadding(0, dp(a, 12f), 0, dp(a, 4f))
            })
            box.addView(button(a, "Yes") { dismiss(); onYes() }, rowLp(a))
            box.addView(button(a, "Cancel") { dismiss() }, rowLp(a))
        }

    fun pageDialog(a: Activity, current: Int, max: Int, onGo: (Int) -> Unit) =
        show(a, "Go to page (1–$max)") { box, dismiss ->
            val et = EditText(a).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(current.toString())
                setSelectAllOnFocus(true)
                gravity = Gravity.CENTER
                textSize = 18f
                setTextColor(EInk.INK)
                isCursorVisible = false
                background = ContextCompat.getDrawable(a, R.drawable.bg_box_solid)
                setPadding(dp(a, 12f), dp(a, 10f), dp(a, 12f), dp(a, 10f))
            }
            box.addView(et, rowLp(a, 12))
            box.addView(button(a, "Go") {
                et.text.toString().toIntOrNull()?.let { dismiss(); onGo(it.coerceIn(1, max)) }
            }, rowLp(a, 10))
            box.addView(button(a, "Cancel") { dismiss() }, rowLp(a))
        }

    fun fontDialog(a: Activity, onChange: () -> Unit) =
        show(a, "Font & Size") { box, dismiss ->
            fun stepRow(name: String, value: () -> String, step: (Int) -> Unit) {
                val row = LinearLayout(a).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val nameTv = TextView(a).apply {
                    text = name.uppercase(); textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD; setTextColor(EInk.INK)
                }
                val valueTv = TextView(a).apply {
                    text = value(); textSize = 16f; gravity = Gravity.CENTER; setTextColor(EInk.INK)
                }
                val minus = button(a, "−") { step(-1); valueTv.text = value(); onChange() }
                val plus = button(a, "+") { step(1); valueTv.text = value(); onChange() }
                row.addView(nameTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(minus, LinearLayout.LayoutParams(dp(a, 48f), dp(a, 48f)))
                row.addView(valueTv, LinearLayout.LayoutParams(dp(a, 64f), ViewGroup.LayoutParams.WRAP_CONTENT))
                row.addView(plus, LinearLayout.LayoutParams(dp(a, 48f), dp(a, 48f)))
                box.addView(row, rowLp(a, 12))
            }

            fun toggleRow(label: String, get: () -> Boolean, set: (Boolean) -> Unit, on: String, off: String) {
                var tv: TextView? = null
                tv = button(a, "$label: ${if (get()) on else off}") {
                    set(!get())
                    tv?.text = "$label: ${if (get()) on else off}".uppercase()
                    onChange()
                }
                box.addView(tv!!, rowLp(a, 12))
            }

            stepRow("Size", { "${Prefs.fontSp(a)} sp" }) { d ->
                Prefs.setFontSp(a, (Prefs.fontSp(a) + 2 * d).coerceIn(12, 40))
            }
            stepRow("Spacing", { String.format("%.1f", Prefs.spacing(a)) }) { d ->
                Prefs.setSpacing(a, (Math.round((Prefs.spacing(a) + 0.1f * d) * 10) / 10f).coerceIn(1.0f, 2.0f))
            }
            toggleRow("Typeface", { Prefs.serif(a) }, { Prefs.setSerif(a, it) }, "Serif", "Sans")
            toggleRow("Refresh flash", { Prefs.flash(a) }, { Prefs.setFlash(a, it) }, "On", "Off")
            box.addView(button(a, "Done") { dismiss() }, rowLp(a, 16))
        }
}
