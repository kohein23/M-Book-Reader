package com.example.einkreader

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import com.example.einkreader.data.Battery
import com.example.einkreader.data.Book
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.databinding.ActivityHomeBinding
import com.example.einkreader.ui.Dialogs
import com.example.einkreader.ui.EInkToast

class HomeActivity : BaseActivity() {
    private lateinit var b: ActivityHomeBinding
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val p = Battery.percent(this@HomeActivity)
            b.battery.level = p
            b.tvBattery.text = "$p%"
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.card.setOnClickListener {
            val cur = currentBook()
            if (cur == null) EInkToast.show(this, "No book yet — tap Open File")
            else openBook(cur)
        }
        b.btnShelf.setOnClickListener { startActivity(Intent(this, BookshelfActivity::class.java)) }
        b.btnOpen.setOnClickListener { openFilePicker() }
        b.btnStats.setOnClickListener { startActivity(Intent(this, StatsActivity::class.java)) }
        b.btnWarm.setOnClickListener { toggleWarm() }
        b.btnFont.setOnClickListener { Dialogs.fontDialog(this) { refresh() } }
        b.btnFull.setOnClickListener { toggleFullscreen() }

        // Tactile bottom bar:  Menu | Back      Prev | Next
        b.nav.navMenu.setOnClickListener { startActivity(Intent(this, BookshelfActivity::class.java)) }
        b.nav.navBack.setOnClickListener { finish() }
        b.nav.navPrev.setOnClickListener { cycleBook(-1) }
        b.nav.navNext.setOnClickListener { cycleBook(1) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun maxContentWidthDp() = 760

    override fun onLibraryChanged() = refresh()
    override fun onSettingsChanged() = refresh()

    private fun currentBook(): Book? =
        Library.get(this, Prefs.currentBook(this)) ?: Library.all(this).maxByOrNull { it.lastOpened }

    private fun openBook(book: Book) {
        startActivity(Intent(this, ReaderActivity::class.java).putExtra(ReaderActivity.EXTRA_BOOK_ID, book.id))
    }

    /** Prev / Next on the home screen choose which book the Continue Reading card shows. */
    private fun cycleBook(dir: Int) {
        val books = Library.all(this).sortedBy { it.title.lowercase() }
        if (books.isEmpty()) return
        val idx = books.indexOfFirst { it.id == currentBook()?.id }.coerceAtLeast(0)
        Prefs.setCurrentBook(this, books[(idx + dir + books.size) % books.size].id)
        refresh()
    }

    private fun refresh() {
        val books = Library.all(this)
        val cur = currentBook()
        if (cur == null) {
            b.tvBookTitle.text = "No book yet"
            b.tvBadge.visibility = View.GONE
            b.tvPercent.text = "—"
            b.seg.progress = 0
        } else {
            b.tvBookTitle.text = cur.title
            b.tvBadge.visibility = View.VISIBLE
            b.tvBadge.text = cur.format
            b.tvPercent.text = "${cur.percent}%"
            b.seg.progress = cur.percent
        }
        val pages = Prefs.pagesRead(this)
        b.btnShelf.bind(R.drawable.ic_shelf, "Bookshelf", "${books.size} book(s)")
        b.btnOpen.bind(R.drawable.ic_open, "Open File", ".txt · .epub")
        b.btnStats.bind(R.drawable.ic_stats, "Reading Stats", "$pages pages")
        b.btnWarm.bind(R.drawable.ic_light, "Warm Light", if (Prefs.warm(this)) "Amber · ON" else "Paper · OFF")
        b.btnFont.bind(
            R.drawable.ic_font, "Font & Size",
            "${Prefs.fontSp(this)} sp · ${if (Prefs.serif(this)) "Serif" else "Sans"}"
        )
        b.btnFull.bind(R.drawable.ic_fullscreen, "Fullscreen Lock", if (Prefs.immersive(this)) "ON" else "OFF")
    }
}
