package com.example.einkreader.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Book(
    val id: String,
    val title: String,
    val format: String,       // "TXT" or "EPUB"
    val path: String,         // converted plain-text copy inside app storage
    val totalChars: Int,
    var offset: Int = 0,      // character offset of the current page start
    var lastOpened: Long = 0L
) {
    val percent: Int
        get() = if (totalChars <= 0) 0 else ((offset.toLong() * 100) / totalChars).toInt().coerceIn(0, 100)
}

object Library {
    private const val KEY = "library"

    fun all(c: Context): List<Book> {
        val sp = Prefs.prefs(c)
        val arr = JSONArray(sp.getString(KEY, "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            val id = o.getString("id")
            Book(
                id, o.getString("title"), o.getString("format"), o.getString("path"), o.getInt("total"),
                sp.getInt("off_$id", 0), sp.getLong("opened_$id", 0L)
            )
        }
    }

    fun get(c: Context, id: String?): Book? = if (id == null) null else all(c).firstOrNull { it.id == id }

    private fun write(c: Context, list: List<Book>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("title", it.title).put("format", it.format)
                    .put("path", it.path).put("total", it.totalChars)
            )
        }
        Prefs.prefs(c).edit().putString(KEY, arr.toString()).apply()
    }

    /** Reading progress is saved automatically (called on every page turn). */
    fun updateProgress(c: Context, id: String, offset: Int) {
        Prefs.prefs(c).edit().putInt("off_$id", offset).putLong("opened_$id", System.currentTimeMillis()).apply()
    }

    fun delete(c: Context, book: Book) {
        File(book.path).delete()
        write(c, all(c).filter { it.id != book.id })
        Prefs.prefs(c).edit().remove("off_${book.id}").remove("opened_${book.id}").apply()
        if (Prefs.currentBook(c) == book.id) Prefs.setCurrentBook(c, null)
    }

    /** Copies + converts a picked .txt/.epub into private plain-text storage. Call off the UI thread. */
    fun importFrom(ctx: Context, uri: Uri): Book {
        val cr = ctx.contentResolver
        var name = "book"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) cur.getString(0)?.let { name = it }
        }
        val lower = name.lowercase()
        val mime = cr.getType(uri) ?: ""
        val isEpub = lower.endsWith(".epub") || mime == "application/epub+zip"
        val isTxt = lower.endsWith(".txt") || (mime == "text/plain" && !isEpub)
        if (!isEpub && !isTxt) throw IllegalArgumentException("Only .txt and .epub files are supported")
        val baseName = name.substringBeforeLast('.', name)

        val (title, text) = if (isEpub) {
            val tmp = File.createTempFile("import", ".epub", ctx.cacheDir)
            val r = try {
                (cr.openInputStream(uri) ?: throw IllegalStateException("Cannot open file")).use { i ->
                    tmp.outputStream().use { o -> i.copyTo(o) }
                }
                EpubParser.parse(tmp)
            } finally {
                tmp.delete()
            }
            Pair(r.title?.takeIf { it.isNotBlank() } ?: baseName, r.text)
        } else {
            val bytes = (cr.openInputStream(uri) ?: throw IllegalStateException("Cannot open file"))
                .use { it.readBytes() }
            Pair(baseName, decodeText(bytes))
        }
        if (text.isBlank()) throw IllegalStateException("No readable text found")

        val id = UUID.randomUUID().toString()
        val dir = File(ctx.filesDir, "books").apply { mkdirs() }
        val out = File(dir, "$id.txt")
        out.writeText(text, Charsets.UTF_8)

        val book = Book(id, title, if (isEpub) "EPUB" else "TXT", out.absolutePath, text.length)
        write(ctx, all(ctx) + book)
        updateProgress(ctx, id, 0)
        Prefs.setCurrentBook(ctx, id)
        return book
    }

    private fun decodeText(b: ByteArray): String {
        var skip = 0
        val cs = when {
            b.size >= 3 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte() && b[2] == 0xBF.toByte() -> { skip = 3; Charsets.UTF_8 }
            b.size >= 2 && b[0] == 0xFF.toByte() && b[1] == 0xFE.toByte() -> { skip = 2; Charsets.UTF_16LE }
            b.size >= 2 && b[0] == 0xFE.toByte() && b[1] == 0xFF.toByte() -> { skip = 2; Charsets.UTF_16BE }
            else -> Charsets.UTF_8
        }
        return String(b, skip, b.size - skip, cs).replace("\r\n", "\n").replace('\r', '\n')
    }
}
