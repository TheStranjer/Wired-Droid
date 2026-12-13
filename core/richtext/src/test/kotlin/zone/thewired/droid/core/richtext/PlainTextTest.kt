package zone.thewired.droid.core.richtext

import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests the shared plain-text flattener of rich-text nodes. */
class PlainTextTest {
    /** A paragraph adds nothing around or between its children. */
    @Test
    fun `a paragraph is its children's text`() {
        val paragraph =
            RichNode.Paragraph(
                listOf(RichNode.Text("a "), RichNode.Mention("https://x.example/@lain", "@lain")),
            )

        assertEquals("a @lain", paragraph.plainText())
    }

    /** The bullet or number of an item is not part of its text. */
    @Test
    fun `a list item is its children's text without the marker`() {
        val item =
            RichNode.ListItem(1, ListMarker.Number(3), listOf(RichNode.Text("a "), RichNode.Text("b")))

        assertEquals("a b", item.plainText())
    }

    /** A forced break stays a break. */
    @Test
    fun `a line break is a newline`() {
        val paragraph =
            RichNode.Paragraph(listOf(RichNode.Text("a"), RichNode.LineBreak, RichNode.Text("b")))

        assertEquals("a\nb", paragraph.plainText())
    }

    /** The address of a link is left out. */
    @Test
    fun `a link shows its children`() {
        val link =
            RichNode.Link(
                "https://e.example",
                listOf(RichNode.Text("the "), RichNode.Emoji("blobcat", "https://e.example/b.png")),
            )

        assertEquals("the :blobcat:", link.plainText())
    }

    /** Formatting is ignored. */
    @Test
    fun `a styled run is its children's text`() {
        val run =
            RichNode.Styled(
                InlineStyle.Bold,
                listOf(RichNode.Text("a "), RichNode.Styled(InlineStyle.Code, listOf(RichNode.Text("b")))),
            )

        assertEquals("a b", run.plainText())
    }

    /** A quoted passage reads as its blocks, without any mark of the quote. */
    @Test
    fun `a quote is its blocks' text, one per line`() {
        val quote =
            RichNode.Quote(
                listOf(
                    RichNode.Paragraph(listOf(RichNode.Text("one"))),
                    RichNode.Quote(listOf(RichNode.Paragraph(listOf(RichNode.Text("two"))))),
                ),
            )

        assertEquals("one\ntwo", quote.plainText())
    }

    /** A heading reads as its words, without its level. */
    @Test
    fun `a heading is its children's text`() {
        val heading = RichNode.Heading(3, listOf(RichNode.Text("a "), RichNode.Text("b")))

        assertEquals("a b", heading.plainText())
    }

    /** A code block keeps its spaces and lines. */
    @Test
    fun `a code block is its text`() {
        assertEquals("a  b\n c", RichNode.CodeBlock("a  b\n c").plainText())
    }

    /** Hashtags and emoji are written the way they are typed. */
    @Test
    fun `a hashtag gets its hash and an emoji its colons`() {
        assertEquals("#wired", RichNode.Hashtag("wired", "https://x.example/tags/wired").plainText())
        assertEquals(":blobcat:", RichNode.Emoji("blobcat", "u").plainText())
    }

    /** A list is joined by the separator, and an empty one is empty. */
    @Test
    fun `blocks are joined by a newline unless told otherwise`() {
        val blocks =
            listOf(
                RichNode.Paragraph(listOf(RichNode.Text("one"))),
                RichNode.Paragraph(listOf(RichNode.Text("two"))),
            )

        assertEquals("one\ntwo", blocks.plainText())
        assertEquals("one two", blocks.plainText(separator = " "))
        assertEquals("", emptyList<RichNode>().plainText())
    }
}
