package com.example.einkreader

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.einkreader.data.Book
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.databinding.ActivityBookshelfBinding
import com.example.einkreader.databinding.ItemBookBinding
import com.example.einkreader.ui.Dialogs

class BookshelfActivity : BaseActivity() {
    private lateinit var b: ActivityBookshelfBinding
    private val adapter = Adapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityBookshelfBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.list.adapter = adapter
        b.list.setOnItemClickListener { _, _, pos, _ -> open(adapter.items[pos]) }
        b.list.setOnItemLongClickListener { _, _, pos, _ ->
            val book = adapter.items[pos]
            Dialogs.confirm(this, "Remove book", "Delete “${book.title}” from the shelf?") {
                Library.delete(this, book)
                reload()
            }
            true
        }

        // Bottom bar here:  Open | Back      Page up | Page down   (instant jumps, no smooth scroll)
        b.nav.navMenu.text = "OPEN"
        b.nav.navMenu.setOnClickListener { openFilePicker() }
        b.nav.navBack.setOnClickListener { finish() }
        b.nav.navPrev.setOnClickListener { b.list.scrollListBy(-(b.list.height * 0.9f).toInt()) }
        b.nav.navNext.setOnClickListener { b.list.scrollListBy((b.list.height * 0.9f).toInt()) }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    override fun maxContentWidthDp() = 760

    override fun onLibraryChanged() = reload()

    private fun open(book: Book) {
        Prefs.setCurrentBook(this, book.id)
        startActivity(Intent(this, ReaderActivity::class.java).putExtra(ReaderActivity.EXTRA_BOOK_ID, book.id))
    }

    private fun reload() {
        adapter.items = Library.all(this).sortedByDescending { it.lastOpened }
        adapter.notifyDataSetChanged()
        b.tvEmpty.visibility = if (adapter.items.isEmpty()) View.VISIBLE else View.GONE
    }

    private inner class Adapter : BaseAdapter() {
        var items: List<Book> = emptyList()
        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val vb = if (convertView == null) ItemBookBinding.inflate(layoutInflater, parent, false)
            else ItemBookBinding.bind(convertView)
            val book = items[position]
            vb.tvTitle.text = book.title
            vb.tvBadge.text = book.format
            vb.tvPercent.text = "${book.percent}%"
            vb.seg.progress = book.percent
            return vb.root
        }
    }
}
