package com.filestohtml

import android.util.Base64

/**
 * Converts the raw bytes of a supported file into a single, self-contained HTML
 * document. The output embeds all content (including images, as base64 data
 * URIs) so the resulting `.html` file can be opened in any browser or uploaded
 * to Claude without external dependencies.
 */
object FileToHtmlConverter {

    /** Result of a conversion: the HTML string plus a suggested output filename. */
    data class Result(val html: String, val suggestedName: String)

    /**
     * @param bytes      raw file contents
     * @param fileName   original file name (used to detect type and name output)
     * @param mimeType   optional MIME type hint from the content resolver
     */
    fun convert(bytes: ByteArray, fileName: String, mimeType: String?): Result {
        val baseName = fileName.substringBeforeLast('.', fileName)
        val ext = fileName.substringAfterLast('.', "").lowercase()

        val body: String = when {
            isImage(ext, mimeType) -> imageBody(bytes, ext, mimeType)
            ext == "html" || ext == "htm" -> return Result(
                // Already HTML — return as-is so nothing is double-escaped.
                String(bytes, Charsets.UTF_8),
                "$baseName.html"
            )
            ext == "md" || ext == "markdown" -> markdownBody(decodeText(bytes))
            ext == "csv" -> csvBody(decodeText(bytes))
            ext == "tsv" -> csvBody(decodeText(bytes), delimiter = '\t')
            ext == "json" -> preBody(decodeText(bytes))
            else -> preBody(decodeText(bytes)) // txt, log, code, unknown text
        }

        return Result(wrapDocument(fileName, body), "$baseName.html")
    }

    private fun isImage(ext: String, mimeType: String?): Boolean {
        if (mimeType?.startsWith("image/") == true) return true
        return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "svg")
    }

    private fun decodeText(bytes: ByteArray): String = String(bytes, Charsets.UTF_8)

    /** Wraps a body fragment in a complete, styled HTML5 document. */
    private fun wrapDocument(title: String, body: String): String {
        return """
            |<!DOCTYPE html>
            |<html lang="en">
            |<head>
            |<meta charset="utf-8">
            |<meta name="viewport" content="width=device-width, initial-scale=1">
            |<title>${escape(title)}</title>
            |<style>
            |  body { font-family: -apple-system, system-ui, "Segoe UI", Roboto, sans-serif;
            |         line-height: 1.6; max-width: 900px; margin: 2rem auto; padding: 0 1rem; color: #222; }
            |  pre { background: #f4f4f4; padding: 1rem; border-radius: 6px; overflow-x: auto;
            |        white-space: pre-wrap; word-wrap: break-word; }
            |  table { border-collapse: collapse; width: 100%; }
            |  th, td { border: 1px solid #ccc; padding: 6px 10px; text-align: left; }
            |  th { background: #f0f0f0; }
            |  img { max-width: 100%; height: auto; }
            |  h1, h2, h3 { line-height: 1.25; }
            |  code { background: #f4f4f4; padding: 2px 4px; border-radius: 3px; }
            |</style>
            |</head>
            |<body>
            |$body
            |</body>
            |</html>
        """.trimMargin()
    }

    private fun preBody(text: String): String = "<pre>${escape(text)}</pre>"

    private fun imageBody(bytes: ByteArray, ext: String, mimeType: String?): String {
        val mime = mimeType ?: when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "svg" -> "image/svg+xml"
            else -> "image/$ext"
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "<img src=\"data:$mime;base64,$b64\" alt=\"embedded image\">"
    }

    /** Renders CSV/TSV as an HTML table. Handles quoted fields and embedded delimiters. */
    private fun csvBody(text: String, delimiter: Char = ','): String {
        val rows = parseDelimited(text, delimiter)
        if (rows.isEmpty()) return "<p>(empty)</p>"
        val sb = StringBuilder("<table>\n")
        rows.forEachIndexed { index, row ->
            val cellTag = if (index == 0) "th" else "td"
            sb.append("  <tr>")
            row.forEach { cell -> sb.append("<$cellTag>${escape(cell)}</$cellTag>") }
            sb.append("</tr>\n")
        }
        sb.append("</table>")
        return sb.toString()
    }

    private fun parseDelimited(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var field = StringBuilder()
        var row = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes -> when {
                    c == '"' && i + 1 < text.length && text[i + 1] == '"' -> { field.append('"'); i++ }
                    c == '"' -> inQuotes = false
                    else -> field.append(c)
                }
                c == '"' -> inQuotes = true
                c == delimiter -> { row.add(field.toString()); field = StringBuilder() }
                c == '\n' -> {
                    row.add(field.toString()); field = StringBuilder()
                    rows.add(row); row = mutableListOf()
                }
                c == '\r' -> { /* skip; handled by \n */ }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows.filterNot { it.size == 1 && it[0].isEmpty() }
    }

    /**
     * Minimal, dependency-free Markdown subset: headings, bold, italic, inline
     * code, fenced code blocks, links, unordered lists, and paragraphs. This is
     * intentionally lightweight — not a full CommonMark implementation.
     */
    private fun markdownBody(md: String): String {
        val out = StringBuilder()
        val lines = md.replace("\r\n", "\n").split("\n")
        var i = 0
        var inList = false

        fun closeList() {
            if (inList) { out.append("</ul>\n"); inList = false }
        }

        while (i < lines.size) {
            val line = lines[i]
            when {
                line.startsWith("```") -> {
                    closeList()
                    val code = StringBuilder()
                    i++
                    while (i < lines.size && !lines[i].startsWith("```")) {
                        code.append(lines[i]).append("\n"); i++
                    }
                    out.append("<pre><code>${escape(code.toString().trimEnd('\n'))}</code></pre>\n")
                }
                line.startsWith("### ") -> { closeList(); out.append("<h3>${inline(line.substring(4))}</h3>\n") }
                line.startsWith("## ") -> { closeList(); out.append("<h2>${inline(line.substring(3))}</h2>\n") }
                line.startsWith("# ") -> { closeList(); out.append("<h1>${inline(line.substring(2))}</h1>\n") }
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                    if (!inList) { out.append("<ul>\n"); inList = true }
                    out.append("  <li>${inline(line.trimStart().substring(2))}</li>\n")
                }
                line.isBlank() -> closeList()
                else -> { closeList(); out.append("<p>${inline(line)}</p>\n") }
            }
            i++
        }
        closeList()
        return out.toString()
    }

    /** Applies inline Markdown formatting after HTML-escaping the text. */
    private fun inline(text: String): String {
        var s = escape(text)
        // Links: [label](url)
        s = Regex("""\[([^\]]+)]\(([^)]+)\)""").replace(s) { m ->
            "<a href=\"${m.groupValues[2]}\">${m.groupValues[1]}</a>"
        }
        s = Regex("""\*\*([^*]+)\*\*""").replace(s) { "<strong>${it.groupValues[1]}</strong>" }
        s = Regex("""\*([^*]+)\*""").replace(s) { "<em>${it.groupValues[1]}</em>" }
        s = Regex("""`([^`]+)`""").replace(s) { "<code>${it.groupValues[1]}</code>" }
        return s
    }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
