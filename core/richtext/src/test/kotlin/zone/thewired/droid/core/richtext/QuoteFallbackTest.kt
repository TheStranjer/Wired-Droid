package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuoteFallbackTest {
    private val paragraphShape =
        """<p>text</p><p class="quote-inline">RE: <a href="https://x.example/1">x</a></p>"""

    private val spanShape =
        """<p>text<span class="quote-inline"><br/><br/>RE: <a href=" https://x.example/2 ">y</a></span></p>"""

    private val onlyText: List<RichNode> = listOf(Paragraph(listOf(Text("text"))))

    private fun parse(
        html: String,
        isHidden: Boolean,
    ): List<RichNode> = RichTextParser.parse(html = html, emojis = emptyMap(), isQuoteFallbackHidden = isHidden)

    @Test
    fun `drops a paragraph with the quote class when hidden`() {
        assertEquals(onlyText, parse(paragraphShape, isHidden = true))
    }

    @Test
    fun `drops a span with the quote class inside a paragraph when hidden`() {
        assertEquals(onlyText, parse(spanShape, isHidden = true))
    }

    @Test
    fun `drops an element whose class list holds the quote class when hidden`() {
        val html = """<p>text</p><div class="foo quote-inline">RE: gone</div>"""
        assertEquals(onlyText, parse(html, isHidden = true))
    }

    @Test
    fun `keeps the fallback line and its link when not hidden`() {
        val nodes = parse(paragraphShape, isHidden = false)
        assertEquals(2, nodes.size)
        assertEquals(
            Paragraph(
                listOf(Text("RE: "), RichNode.Link("https://x.example/1", listOf(Text("x")))),
            ),
            nodes[1],
        )
    }

    @Test
    fun `lists the links of both fallback shapes`() {
        assertEquals(setOf("https://x.example/1"), RichTextParser.quoteFallbackLinks(paragraphShape))
        assertEquals(setOf("https://x.example/2"), RichTextParser.quoteFallbackLinks(spanShape))
    }

    @Test
    fun `lists no link without the quote class`() {
        assertTrue(RichTextParser.quoteFallbackLinks("""<p>RE: <a href="https://x.example/1">x</a></p>""").isEmpty())
    }

    @Test
    fun `leaves out a link outside the fallback`() {
        val html = """<p><a href="https://other.example">o</a></p>$paragraphShape"""
        assertEquals(setOf("https://x.example/1"), RichTextParser.quoteFallbackLinks(html))
    }
}
