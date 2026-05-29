package com.filestohtml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the non-image conversion paths (which do not touch the Android
 * framework). Image conversion relies on android.util.Base64 and is covered by
 * instrumented tests instead.
 */
class FileToHtmlConverterTest {

    private fun convert(content: String, name: String, mime: String? = null) =
        FileToHtmlConverter.convert(content.toByteArray(Charsets.UTF_8), name, mime)

    @Test
    fun plainTextIsEscapedInsidePre() {
        val result = convert("a < b & c > d", "notes.txt")
        assertTrue(result.html.contains("<pre>a &lt; b &amp; c &gt; d</pre>"))
        assertEquals("notes.html", result.suggestedName)
    }

    @Test
    fun csvBecomesTableWithHeaderRow() {
        val result = convert("name,age\nAlice,30\nBob,25", "people.csv")
        assertTrue(result.html.contains("<th>name</th><th>age</th>"))
        assertTrue(result.html.contains("<td>Alice</td><td>30</td>"))
    }

    @Test
    fun csvHandlesQuotedDelimiters() {
        val result = convert("\"a,b\",c\n1,2", "q.csv")
        assertTrue(result.html.contains("<th>a,b</th><th>c</th>"))
    }

    @Test
    fun markdownHeadingsAndEmphasis() {
        val result = convert("# Title\n\nSome **bold** and *italic* text.", "doc.md")
        assertTrue(result.html.contains("<h1>Title</h1>"))
        assertTrue(result.html.contains("<strong>bold</strong>"))
        assertTrue(result.html.contains("<em>italic</em>"))
    }

    @Test
    fun markdownLinkAndCode() {
        val result = convert("See [site](https://x.test) and `code`.", "doc.md")
        assertTrue(result.html.contains("<a href=\"https://x.test\">site</a>"))
        assertTrue(result.html.contains("<code>code</code>"))
    }

    @Test
    fun existingHtmlIsPassedThroughUnescaped() {
        val html = "<!DOCTYPE html><html><body><h1>Hi</h1></body></html>"
        val result = convert(html, "page.html")
        assertEquals(html, result.html)
    }

    @Test
    fun outputIsSelfContainedDocument() {
        val result = convert("hello", "a.txt")
        assertTrue(result.html.startsWith("<!DOCTYPE html>"))
        assertTrue(result.html.contains("<meta charset=\"utf-8\">"))
    }
}
