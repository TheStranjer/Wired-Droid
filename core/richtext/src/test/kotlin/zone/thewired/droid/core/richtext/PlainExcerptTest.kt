package zone.thewired.droid.core.richtext

import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks the one-line previews of post HTML. */
class PlainExcerptTest {
    private val emojis = mapOf("blobcat" to "https://x.example/emoji/blobcat.png")

    private fun excerpt(
        html: String,
        contentWarning: String = "",
    ): String = PlainExcerpt.from(html, contentWarning, emojis)

    @Test
    fun `flattens paragraphs, links, mentions, hashtags and emoji into one line`() {
        val html =
            """<p>Hi <span class="h-card">""" +
                """<a href="https://x.example/@lain" class="u-url mention">@<span>lain</span></a></span> """ +
                """<a href="https://x.example/tags/wired" class="mention hashtag" rel="tag">""" +
                """#<span>wired</span></a> :blobcat:</p>""" +
                """<p>see <a href="https://e.example/a">page</a><br>now</p>"""
        assertEquals("Hi @lain #wired :blobcat: see page now", excerpt(html))
    }

    @Test
    fun `leaves formatting out`() {
        assertEquals("bold x", excerpt("<p><b>bold</b> <code>x</code></p>"))
    }

    @Test
    fun `reads a list as its items' text`() {
        assertEquals("one two", excerpt("<ul><li>one</li><li>two</li></ul>"))
    }

    @Test
    fun `reads a quote as its blocks' text`() {
        assertEquals("a b", excerpt("<p>a</p><blockquote><p>b</p></blockquote>"))
    }

    @Test
    fun `reads a heading and a code block as their text`() {
        assertEquals("T a b", excerpt("<h1>T</h1><pre>a\n b</pre>"))
    }

    @Test
    fun `keeps a text that fits whole`() {
        val text = "a".repeat(PlainExcerpt.LENGTH)
        assertEquals(text, excerpt("<p>$text</p>"))
    }

    @Test
    fun `cuts a longer text after 140 characters and marks the cut`() {
        val html = "<p>${"a".repeat(PlainExcerpt.LENGTH + 1)}</p>"
        assertEquals("a".repeat(PlainExcerpt.LENGTH) + "…", excerpt(html))
    }

    @Test
    fun `does not leave a space in front of the cut mark`() {
        val html = "<p>${"a".repeat(PlainExcerpt.LENGTH - 1)} bcd</p>"
        assertEquals("a".repeat(PlainExcerpt.LENGTH - 1) + "…", excerpt(html))
    }

    @Test
    fun `shows the content warning instead of the text it hides`() {
        assertEquals("spoilers ahead", excerpt("<p>secret</p>", contentWarning = "  spoilers\nahead "))
    }

    @Test
    fun `shows nothing for a post without text`() {
        assertEquals("", excerpt(""))
    }
}
