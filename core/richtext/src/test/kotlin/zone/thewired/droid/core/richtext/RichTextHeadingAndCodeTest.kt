package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.CodeBlock
import zone.thewired.droid.core.richtext.RichNode.Heading
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks how the parser turns headings and preformatted text into blocks. */
class RichTextHeadingAndCodeTest {
    /** The tree parsed from [html], with no custom emoji. */
    private fun parse(html: String): List<RichNode> = RichTextParser.parse(html, emptyMap())

    /** A paragraph holding [children]. */
    private fun paragraph(vararg children: RichNode): RichNode = Paragraph(children.toList())

    /** A heading of [level] holding [text]. */
    private fun heading(
        level: Int,
        text: String,
    ): RichNode = Heading(level, listOf(Text(text)))

    /** A top-level bullet item holding [text]. */
    private fun bullet(text: String): RichNode = ListItem(1, ListMarker.Bullet, listOf(Text(text)))

    @Test
    fun `drops the newline after pre and before its end`() {
        assertEquals(listOf(CodeBlock("x")), parse("<pre>\nx\n</pre>"))
    }

    @Test
    fun `keeps the space before a line break inside a code block`() {
        assertEquals(listOf(CodeBlock("a \nb")), parse("<pre>a <br>b</pre>"))
    }

    @Test
    fun `keeps only the text of links and drops scripts inside a code block`() {
        assertEquals(
            listOf(CodeBlock("a b")),
            parse("""<pre>a <a href="https://e.example">b</a><script>c</script></pre>"""),
        )
    }

    @Test
    fun `drops an empty code block`() {
        assertEquals(listOf(paragraph(Text("x"))), parse("<pre></pre><p>x</p>"))
    }

    @Test
    fun `a code block inside a link is just its text`() {
        assertEquals(
            listOf(paragraph(Link("https://e.example", listOf(Text("a  b"))))),
            parse("""<a href="https://e.example"><pre>a  b</pre></a>"""),
        )
    }

    @Test
    fun `reads the level of every heading`() {
        assertEquals(listOf(heading(2, "a"), heading(6, "b")), parse("<h2>a</h2><h6>b</h6>"))
    }

    @Test
    fun `a heading inside a list item leaves the marker to what follows it`() {
        assertEquals(
            listOf(heading(2, "a"), bullet("b")),
            parse("<ul><li><h2>a</h2>b</li></ul>"),
        )
    }

    @Test
    fun `a heading inside a link is just its text`() {
        assertEquals(
            listOf(paragraph(Link("https://e.example", listOf(Text("t"))))),
            parse("""<a href="https://e.example"><h1>t</h1></a>"""),
        )
    }
}
