package com.example.einkreader

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextPaint
import android.util.TypedValue
import android.view.KeyEvent
import android.view.View
import com.example.einkreader.data.Battery
import com.example.einkreader.data.Book
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.databinding.ActivityReaderBinding
import com.example.einkreader.ui.Dialogs
import com.example.einkreader.ui.EInk
import com.example.einkreader.ui.EInkFlash
import com.example.einkreader.ui.PageView
import com.example.einkreader.ui.Paginator
import java.io.File

class ReaderActivity : BaseActivity() {
    companion object {
        const val EXTRA_BOOK_ID = "book_id"
    }

    private lateinit var b: ActivityReaderBinding
    private lateinit var book: Book

    @Volatile private var text: String? = null
    private var starts = IntArray(0)
    private var page = 0
    private var gen = 0
    private var ready = false
    private var viewW = 0
    private var viewH = 0
    private var resumedAt = 0L

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val p = Battery.percent(this@ReaderActivity)
            b.battery.level = p
            b.tvBattery.text = "$p%"
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val loaded = Library.get(this, intent.getStringExtra(EXTRA_BOOK_ID))
        if (loaded == null) { finish(); return }
        book = loaded
        Prefs.setCurrentBook(this, book.id)

        b = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Wider margins on tablets so lines stay a comfortable length.
        val side = EInk.dp(this, if (resources.configuration.smallestScreenWidthDp >= 600) 56f else 26f)
        b.pageView.setPadding(side, EInk.dp(this, 22f), side, EInk.dp(this, 12f))
        b.pageView.onSized = { w, h -> viewW = w; viewH = h; paginate() }
        b.pageView.onTap = { zone ->
            when (zone) {
                PageView.Zone.PREV -> turn(-1)
                PageView.Zone.NEXT -> turn(1)
                PageView.Zone.MENU -> showMenu()
            }
        }
    }

    override fun maxContentWidthDp() = 820

    override fun onResume() {
        super.onResume()
        if (!::b.isInitialized) return
        resumedAt = SystemClock.elapsedRealtime()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        if (!::b.isInitialized) { super.onPause(); return }
        Prefs.addSeconds(this, (SystemClock.elapsedRealtime() - resumedAt) / 1000)
        handler.removeCallbacks(tick)
        super.onPause()
    }

    // Volume keys turn pages: Up = previous, Down = next.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> { if (event.repeatCount == 0) turn(-1); true }
        KeyEvent.KEYCODE_VOLUME_DOWN -> { if (event.repeatCount == 0) turn(1); true }
        else -> super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) true
        else super.onKeyUp(keyCode, event)

    private fun makePaint(): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, Prefs.fontSp(this@ReaderActivity).toFloat(), resources.displayMetrics
        )
        // Serif for English; Android falls back per-glyph to the system Myanmar font.
        typeface = if (Prefs.serif(this@ReaderActivity)) Typeface.SERIF else Typeface.SANS_SERIF
        color = EInk.INK
    }

    /** (Re)build the page list in the background; keeps the reader at the same text position. */
    private fun paginate() {
        if (viewW <= 0 || viewH <= 0) return
        ready = false
        val keep = if (starts.isNotEmpty()) starts[page.coerceIn(0, starts.size - 1)] else book.offset
        val my = ++gen
        b.tvLoading.visibility = View.VISIBLE
        val paint = makePaint()
        val spacing = Prefs.spacing(this)
        val w = viewW
        val h = viewH
        Thread {
            val t = text ?: File(book.path).readText(Charsets.UTF_8).also { text = it }
            val res = Paginator(t, paint, w, h, spacing).run { gen != my }
            if (res != null && res.isNotEmpty()) {
                runOnUiThread {
                    if (gen == my) {
                        starts = res
                        page = pageFor(keep)
                        b.pageView.applyStyle(makePaint(), spacing)
                        b.tvLoading.visibility = View.GONE
                        ready = true
                        showPage(false)
                    }
                }
            }
        }.start()
    }

    private fun pageFor(offset: Int): Int {
        var lo = 0
        var hi = starts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (starts[mid] <= offset) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun showPage(flash: Boolean) {
        val t = text ?: return
        if (starts.isEmpty()) return
        if (flash) EInkFlash.flash(this)
        val s = starts[page]
        val e = if (page + 1 < starts.size) starts[page + 1] else t.length
        b.pageView.setPageText(t.substring(s, e))
        b.tvPageInfo.text = "Page ${page + 1} / ${starts.size}"
        // Progress is saved on every page turn.
        Library.updateProgress(this, book.id, if (page == starts.size - 1) t.length else s)
    }

    private fun turn(d: Int) {
        if (!ready) return
        val np = page + d
        if (np < 0 || np >= starts.size) return
        page = np
        if (d > 0) Prefs.addPages(this, 1)
        showPage(true)
    }

    private fun showMenu() {
        if (!ready) return
        Dialogs.menu(
            this, book.title, listOf<Pair<String, () -> Unit>>(
                "Go to page" to { Dialogs.pageDialog(this, page + 1, starts.size) { p -> page = p - 1; showPage(true) } },
                "Font & Size" to { Dialogs.fontDialog(this) { paginate() } },
                "Warm light: ${if (Prefs.warm(this)) "ON" else "OFF"}" to { toggleWarm() },
                "Fullscreen: ${if (Prefs.immersive(this)) "ON" else "OFF"}" to { toggleFullscreen() },
                "Reading stats" to { startActivity(Intent(this, StatsActivity::class.java)) },
                "Close book" to { finish() }
            )
        )
    }
}
