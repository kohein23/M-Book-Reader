package com.example.einkreader

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.ui.EInk
import com.example.einkreader.ui.EInkFlash

/** Shared behaviour: Paper/Amber theme, E-Ink flash on screen switch, immersive mode, file import. */
abstract class BaseActivity : AppCompatActivity() {

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(if (Prefs.warm(this)) R.style.Theme_EInk_Warm else R.style.Theme_EInk_Paper)
        super.onCreate(savedInstanceState)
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
        Toast.makeText(this, "Importing…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val book = Library.importFrom(this, uri)
                runOnUiThread {
                    Toast.makeText(this, "Added: ${book.title}", Toast.LENGTH_SHORT).show()
                    onLibraryChanged()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
