package com.example.einkreader.data

import android.net.Uri
import java.io.File
import java.util.zip.ZipFile

/** Minimal EPUB -> plain text converter (container.xml -> OPF -> spine -> XHTML). */
object EpubParser {
    class Result(val title: String?, val text: String)

    private val NAMED = mapOf(
        "nbsp" to " ", "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'",
        "mdash" to "—", "ndash" to "–", "hellip" to "…", "ldquo" to "“", "rdquo" to "”",
        "lsquo" to "‘", "rsquo" to "’"
    )

    fun parse(file: File): Result = ZipFile(file).use { zip ->
        val container = zip.readEntry("META-INF/container.xml")
            ?: throw IllegalStateException("Invalid EPUB (no container.xml)")
        val rootTag = Regex("<rootfile\\b[^>]*>", RegexOption.IGNORE_CASE).find(container)?.value
            ?: throw IllegalStateException("Invalid EPUB (no rootfile)")
        val opfPath = attr(rootTag, "full-path")
            ?: throw IllegalStateException("Invalid EPUB (no OPF path)")
        val opf = zip.readEntry(opfPath) ?: throw IllegalStateException("Invalid EPUB (OPF missing)")
        val baseDir = opfPath.substringBeforeLast('/', "")

        val manifest = HashMap<String, String>()
        Regex("<item\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(opf).forEach {
            val id = attr(it.value, "id")
            val href = attr(it.value, "href")
            if (id != null && href != null) manifest[id] = href
        }
        val spine = Regex("<itemref\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(opf)
            .mapNotNull { attr(it.value, "idref") }.toList()

        val title = Regex("<dc:title[^>]*>(.*?)</dc:title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(opf)?.groupValues?.get(1)
            ?.let { decodeEntities(it.replace(Regex("<[^>]+>"), "")).trim() }

        val sb = StringBuilder()
        for (idref in spine) {
            val href = manifest[idref] ?: continue
            val path = resolve(baseDir, Uri.decode(href.substringBefore('#')))
            val html = zip.readEntry(path) ?: continue
            val t = htmlToText(html)
            if (t.isNotBlank()) sb.append(t).append("\n\n")
        }
        Result(title, sb.toString().trim())
    }

    private fun ZipFile.readEntry(name: String): String? {
        val e = getEntry(name) ?: return null
        return getInputStream(e).use { String(it.readBytes(), Charsets.UTF_8) }.removePrefix("\uFEFF")
    }

    private fun attr(tag: String, name: String): String? =
        Regex("\\b$name\\s*=\\s*([\"'])(.*?)\\1", RegexOption.IGNORE_CASE).find(tag)?.groupValues?.get(2)

    private fun resolve(base: String, rel: String): String {
        val parts = ArrayList<String>()
        if (base.isNotEmpty()) parts.addAll(base.split('/'))
        for (s in rel.split('/')) {
            when (s) {
                "", "." -> {}
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.size - 1)
                else -> parts.add(s)
            }
        }
        return parts.joinToString("/")
    }

    fun htmlToText(html: String): String {
        var s = html
        s = s.replace(Regex("(?is)<(script|style|head)\\b.*?</\\1>"), "")
        s = s.replace(Regex("\\s+"), " ")
        s = s.replace(Regex("(?i)<br\\s*/?>"), "\n")
        s = s.replace(Regex("(?i)</(p|div|h[1-6]|li|tr|blockquote|section|article)>"), "\n\n")
        s = s.replace(Regex("<[^>]+>"), "")
        s = decodeEntities(s)
        s = s.replace(Regex("[ \\t]*\\n[ \\t]*"), "\n")
        s = s.replace(Regex("\\n{3,}"), "\n\n")
        return s.trim()
    }

    fun decodeEntities(s: String): String =
        Regex("&(#[xX][0-9a-fA-F]+|#[0-9]+|[a-zA-Z]+);").replace(s) { m ->
            val e = m.groupValues[1]
            val r = runCatching {
                if (e[0] == '#') {
                    val cp = if (e.length > 1 && (e[1] == 'x' || e[1] == 'X')) e.substring(2).toInt(16)
                    else e.substring(1).toInt()
                    String(Character.toChars(cp))
                } else NAMED[e]
            }.getOrNull()
            r ?: m.value
        }
}
