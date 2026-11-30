package zone.thewired.droid.feature.dms

import kotlin.test.Test
import kotlin.test.assertEquals

class ExcerptTest {
    @Test
    fun `strips the markup and keeps the text`() {
        assertEquals("Hello world", excerptOf("<p>Hello <strong>world</strong></p>"))
    }

    @Test
    fun `separates paragraphs and line breaks by a space`() {
        assertEquals("one two three", excerptOf("<p>one</p><p>two<br>three</p>"))
    }

    @Test
    fun `shows links, mentions, hashtags and emoji as text`() {
        val html =
            """<p><a href="https://x.example/p">page</a> """ +
                """<a href="https://x.example/@lain" class="mention">@lain</a> """ +
                """<a href="https://x.example/tags/wired" class="mention hashtag" rel="tag">#wired</a> :blobcat:</p>"""
        val emojis = mapOf("blobcat" to "https://x.example/blobcat.png")
        assertEquals("page @lain #wired :blobcat:", excerptOf(html, emojis))
    }

    @Test
    fun `collapses whitespace`() {
        assertEquals("a b", excerptOf("<p>  a \n\n  b  </p>"))
    }

    @Test
    fun `keeps a text of exactly 100 characters`() {
        val text = "x".repeat(EXCERPT_LENGTH)
        assertEquals(text, excerptOf("<p>$text</p>"))
    }

    @Test
    fun `cuts a longer text to 100 characters with an ellipsis`() {
        val shown = excerptOf("<p>${"x".repeat(EXCERPT_LENGTH + 1)}</p>")
        assertEquals(EXCERPT_LENGTH, shown.length)
        assertEquals("x".repeat(EXCERPT_LENGTH - 1) + "…", shown)
    }

    @Test
    fun `is empty for html without text`() {
        assertEquals("", excerptOf(""))
    }
}
