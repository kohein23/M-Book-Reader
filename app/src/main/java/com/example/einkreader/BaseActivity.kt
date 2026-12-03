package com.example.einkreader

import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.ui.EInk
import com.example.einkreader.ui.EInkFlash
import com.example.einkreader.ui.EInkToast
import com.example.einkreader.ui.PaperDrawable

/** Shared behaviour: Paper/Amber theme, E-Ink flash on screen switch, immersive mode, file import. */
abstract class BaseActivity : AppCompatActivity() {

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(if (Prefs.warm(this)) R.style.Theme_EInk_Warm else R.style.Theme_EInk_Paper)
        super.onCreate(savedInstanceState)
        // Draw edge-to-edge, including behind the camera cutout / notch.
        window.setBackgroundDrawable(PaperDrawable(this))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 28) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
    }

    /** Max width of the content column. On tablets the column is centred on the paper. */
    protected open fun maxContentWidthDp(): Int = 640

    /** Wraps every screen so content stays clear of the notch / any visible system bars. */
    override fun setContentView(view: View) {
        val container = FrameLayout(this)
        container.background = PaperDrawable(this)
        val maxPx = EInk.dp(this, maxContentWidthDp().toFloat())
        val w = if (resources.displayMetrics.widthPixels > maxPx) maxPx else ViewGroup.LayoutParams.MATCH_PARENT
        container.addView(view, FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL))
        ViewCompat.setOnApplyWindowInsetsListener(container) { v, insets ->
            val i = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(i.left, i.top, i.right, i.bottom)
            WindowInsetsCompat.CONSUMED
        }
        super.setContentView(container)
    }

    override fun onResume() {
        super.onResume()
        applySystemBars()
        window.decorView.post { EInkFlash.flash(this) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applySystemBars()
    }

    protected fun applySystemBars() {
        val paper = EInk.paper(this)
        window.statusBarColor = paper
        window.navigationBarColor = paper
        val c = WindowCompat.getInsetsController(window, window.decorView)
        c.isAppearanceLightStatusBars = true
        c.isAppearanceLightNavigationBars = true
        if (Prefs.immersive(this)) {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            c.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun toggleWarm() {
        Prefs.setWarm(this, !Prefs.warm(this))
        recreate()
    }

    fun toggleFullscreen() {
        Prefs.setImmersive(this, !Prefs.immersive(this))
        applySystemBars()
        onSettingsChanged()
    }

    fun openFilePicker() {
        picker.launch(arrayOf("text/plain", "application/epub+zip", "application/octet-stream"))
    }

    open fun onLibraryChanged() {}
    open fun onSettingsChanged() {}

    private fun importUri(uri: Uri) {
        EInkToast.show(this, "Importing…")
        Thread {
            try {
                val book = Library.importFrom(this, uri)
                runOnUiThread {
                    EInkToast.show(this, "Added: ${book.title}")
                    onLibraryChanged()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    EInkToast.show(this, "Import failed: ${e.message}")
                }
            }
        }.start()
    }
}
