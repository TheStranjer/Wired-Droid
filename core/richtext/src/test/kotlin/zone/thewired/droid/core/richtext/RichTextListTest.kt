package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks how the parser turns lists into list items. */
class RichTextListTest {
    private val emojis = mapOf("blobcat" to "https://x.example/emoji/blobcat.png")

    private fun parse(html: String): List<RichNode> = RichTextParser.parse(html, emojis)

    private fun paragraph(vararg children: RichNode): RichNode = Paragraph(children.toList())

    /** A list item [depth] lists deep behind [marker], holding [children]. */
    private fun item(
        depth: Int,
        marker: ListMarker,
        vararg children: RichNode,
    ): RichNode = ListItem(depth, marker, children.toList())

    @Test
    fun `turns an unordered list into bullet items`() {
        assertEquals(
            listOf(item(1, ListMarker.Bullet, Text("one")), item(1, ListMarker.Bullet, Text("two"))),
            parse("<ul> <li>one</li> <li>two</li> </ul>"),
        )
    }

    @Test
    fun `numbers the items of an ordered list from one`() {
        assertEquals(
            listOf(item(1, ListMarker.Number(1), Text("a")), item(1, ListMarker.Number(2), Text("b"))),
            parse("<ol><li>a</li><li>b</li></ol>"),
        )
    }

    @Test
    fun `numbers an ordered list from its start attribute`() {
        assertEquals(
            listOf(item(1, ListMarker.Number(3), Text("a")), item(1, ListMarker.Number(4), Text("b"))),
            parse("""<ol start="3"><li>a</li><li>b</li></ol>"""),
        )
        assertEquals(
            listOf(item(1, ListMarker.Number(1), Text("a"))),
            parse("""<ol start="x"><li>a</li></ol>"""),
        )
    }

    @Test
    fun `nests a list inside an item one level deeper`() {
        assertEquals(
            listOf(
                item(1, ListMarker.Bullet, Text("one")),
                item(2, ListMarker.Bullet, Text("inner")),
                paragraph(Text("after")),
                item(1, ListMarker.Bullet, Text("two")),
            ),
            parse("<ul><li>one<ul><li>inner</li></ul>after</li><li>two</li></ul>"),
        )
    }

    @Test
    fun `keeps links, mentions and emoji inside an item`() {
        val html =
            """<ul><li>hi <a href="https://x.example/@lain" class="mention">@lain</a> :blobcat: """ +
                """<a href="https://e.example">site</a></li></ul>"""
        assertEquals(
            listOf(
                item(
                    1,
                    ListMarker.Bullet,
                    Text("hi "),
                    Mention("https://x.example/@lain", "@lain"),
                    Text(" "),
                    Emoji("blobcat", "https://x.example/emoji/blobcat.png"),
                    Text(" "),
                    Link("https://e.example", listOf(Text("site"))),
                ),
            ),
            parse(html),
        )
    }

    @Test
    fun `an item of paragraphs keeps its first paragraph as the item`() {
        assertEquals(
            listOf(item(1, ListMarker.Bullet, Text("one")), paragraph(Text("more"))),
            parse("<ul><li><p>one</p><p>more</p></li></ul>"),
        )
    }

    @Test
    fun `an empty item does not turn the next paragraph into an item`() {
        assertEquals(listOf(paragraph(Text("after"))), parse("<ul><li></li></ul><p>after</p>"))
    }

    @Test
    fun `a list item outside a list is a paragraph`() {
        assertEquals(listOf(paragraph(Text("stray"))), parse("<li>stray</li>"))
    }

    @Test
    fun `keeps a list inside a link as part of the link`() {
        assertEquals(
            listOf(paragraph(Link("https://e.example", listOf(Text("xy"))))),
            parse("""<a href="https://e.example"><ul><li>x</li></ul>y</a>"""),
        )
    }
}
