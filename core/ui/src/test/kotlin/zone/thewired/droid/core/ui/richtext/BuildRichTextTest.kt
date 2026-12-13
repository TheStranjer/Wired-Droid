package zone.thewired.droid.core.ui.richtext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import zone.thewired.droid.core.richtext.InlineStyle
import zone.thewired.droid.core.richtext.ListMarker
import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.RichNode.CodeBlock
import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.Hashtag
import zone.thewired.droid.core.richtext.RichNode.Heading
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Quote
import zone.thewired.droid.core.richtext.RichNode.Styled
import zone.thewired.droid.core.richtext.RichNode.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class BuildRichTextTest {
    private val linkColor = Color.Red
    private val clicks = mutableListOf<RichLink>()

    private val styles =
        RichTextStyles(
            linkColor = linkColor,
            codeFontFamily = FontFamily.Monospace,
            headingFontFamily = FontFamily.Serif,
            codeBackground = Color.Blue,
        )

    private fun build(vararg nodes: RichNode): Pair<AnnotatedString, Map<String, String>> =
        buildRichText(nodes.toList(), styles) { clicks += it }

    /** A run of [children] set in [style]. */
    private fun styled(
        style: InlineStyle,
        vararg children: RichNode,
    ): Styled = Styled(style, children.toList())

    /** A quote holding [children]. */
    private fun quote(vararg children: RichNode): Quote = Quote(children.toList())

    /** A paragraph holding [text]. */
    private fun paragraph(text: String): Paragraph = Paragraph(listOf(Text(text)))

    /** A bullet item holding [text], [depth] lists deep. */
    private fun bullet(
        text: String,
        depth: Int = 1,
    ): ListItem = ListItem(depth, ListMarker.Bullet, listOf(Text(text)))

    private fun linksIn(text: AnnotatedString): List<AnnotatedString.Range<LinkAnnotation>> =
        text.getLinkAnnotations(0, text.length)

    private fun AnnotatedString.Range<LinkAnnotation>.click() {
        (item as LinkAnnotation.Clickable).linkInteractionListener?.onClick(item)
    }

    @Test
    fun `empty input gives empty text and no emoji`() {
        val (text, emojis) = build()

        assertEquals("", text.text)
        assertTrue(emojis.isEmpty())
        assertTrue(linksIn(text).isEmpty())
    }

    @Test
    fun `paragraphs are separated by a blank line`() {
        val (text, _) = build(Paragraph(listOf(Text("one"))), Paragraph(listOf(Text("two"))))

        assertEquals("one\n\ntwo", text.text)
    }

    @Test
    fun `list items show their marker, one per line`() {
        val (bullets, _) =
            build(
                ListItem(1, ListMarker.Bullet, listOf(Text("a"))),
                ListItem(1, ListMarker.Bullet, listOf(Text("b"))),
            )
        val (numbers, _) =
            build(
                ListItem(1, ListMarker.Number(3), listOf(Text("a"))),
                ListItem(1, ListMarker.Number(4), listOf(Text("b"))),
            )

        assertEquals("• a\n• b", bullets.text)
        assertEquals("3. a\n4. b", numbers.text)
    }

    @Test
    fun `a list item is set off from a paragraph by a blank line`() {
        val (text, _) =
            build(
                Paragraph(listOf(Text("p"))),
                ListItem(1, ListMarker.Bullet, listOf(Text("a"))),
                Paragraph(listOf(Text("q"))),
            )

        assertEquals(listOf("p", "", "• a", "", "q"), text.text.lines())
    }

    @Test
    fun `a link inside a list item stays clickable`() {
        val link = Link("https://x.example/a", listOf(Text("page")))

        val (text, _) = build(ListItem(1, ListMarker.Bullet, listOf(link)))

        assertEquals("• page", text.text)
        val annotation = linksIn(text).single()
        assertEquals(2, annotation.start)
        assertEquals(6, annotation.end)
        annotation.click()
        assertEquals(listOf<RichLink>(RichLink.Url("https://x.example/a")), clicks)
    }

    @Test
    fun `list items keep their plain text`() {
        val (text, _) = build(bullet("a"), bullet("b"))

        assertEquals("• a\n• b", text.text)
    }

    @Test
    fun `each list item is a paragraph of its own ending after its newline`() {
        val (text, _) = build(bullet("a"), bullet("b"))

        assertEquals(listOf(0 to 4, 4 to 7), text.paragraphStyles.map { it.start to it.end })
    }

    @Test
    fun `a nested item is indented one level further`() {
        val (text, _) = build(bullet("a"), bullet("b", depth = 2))

        assertEquals(
            listOf(TextIndent(0.sp, 14.sp), TextIndent(16.sp, 30.sp)),
            text.paragraphStyles.map { it.item.textIndent },
        )
    }

    @Test
    fun `indentation stops growing after four levels`() {
        val (text, _) = build(bullet("a", depth = 9))

        val style = text.paragraphStyles.single().item

        assertEquals(TextIndent(48.sp, 62.sp), style.textIndent)
    }

    @Test
    fun `a paragraph after a list keeps its blank line outside the item's style`() {
        val (text, _) = build(bullet("a"), Paragraph(listOf(Text("q"))))

        assertEquals("• a\n\nq", text.text)
        assertEquals(listOf(0 to 4), text.paragraphStyles.map { it.start to it.end })
    }

    @Test
    fun `the marker takes the link colour`() {
        val (text, _) = build(bullet("a"))

        assertEquals(listOf(AnnotatedString.Range(SpanStyle(color = Color.Red), 0, 2)), text.spanStyles)
    }

    @Test
    fun `a quoted paragraph starts with the quote bar`() {
        val (text, _) = build(quote(paragraph("q")))

        assertEquals("│ q", text.text)
        assertEquals(listOf(AnnotatedString.Range(SpanStyle(color = Color.Red), 0, 2)), text.spanStyles)
        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(16.sp, 28.sp), style.textIndent)
    }

    @Test
    fun `quoted paragraphs are separated by a blank line`() {
        val (text, _) = build(quote(paragraph("a"), paragraph("b")))

        assertEquals("│ a\n\n│ b", text.text)
        val first = text.paragraphStyles.first()
        assertEquals(0 to 4, first.start to first.end)
    }

    @Test
    fun `a list inside a quote indents on top of the quote`() {
        val (text, _) = build(quote(bullet("a")))

        assertEquals("│ • a", text.text)
        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(16.sp, 42.sp), style.textIndent)
    }

    @Test
    fun `a nested quote goes one step further in`() {
        val (text, _) = build(quote(quote(paragraph("a"))))

        assertEquals("│ a", text.text)
        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(32.sp, 44.sp), style.textIndent)
    }

    @Test
    fun `quote indentation stops growing after four levels`() {
        val (text, _) = build(quote(quote(quote(quote(quote(paragraph("a")))))))

        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(64.sp, 76.sp), style.textIndent)
    }

    @Test
    fun `a heading is bold and larger in the heading face`() {
        val (major, _) = build(Heading(1, listOf(Text("T"))))
        val (second, _) = build(Heading(2, listOf(Text("T"))))
        val (minor, _) = build(Heading(4, listOf(Text("T"))))
        val bold = SpanStyle(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)

        assertEquals("T", major.text)
        assertEquals(listOf(AnnotatedString.Range(bold.copy(fontSize = 1.25.em), 0, 1)), major.spanStyles)
        assertEquals(listOf(AnnotatedString.Range(bold.copy(fontSize = 1.25.em), 0, 1)), second.spanStyles)
        assertEquals(listOf(AnnotatedString.Range(bold.copy(fontSize = 1.1.em), 0, 1)), minor.spanStyles)
        val style = major.paragraphStyles.single().item
        assertEquals(TextIndent(0.sp, 0.sp), style.textIndent)
    }

    @Test
    fun `headings and code blocks are set off from their neighbours by a blank line`() {
        val (text, _) = build(Heading(1, listOf(Text("T"))), paragraph("p"), CodeBlock("c"), bullet("b"))

        assertEquals(listOf("T", "", "p", "", "c", "", "• b"), text.text.lines())
    }

    @Test
    fun `a code block keeps its lines in the code face on the code background`() {
        val (text, _) = build(CodeBlock("a\n  b"))

        assertEquals("a\n  b", text.text)
        val code = SpanStyle(fontFamily = FontFamily.Monospace, background = Color.Blue)
        assertEquals(listOf(AnnotatedString.Range(code, 0, 5)), text.spanStyles)
        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(8.sp, 8.sp), style.textIndent)
    }

    @Test
    fun `a quoted code block indents on top of the quote`() {
        val (text, _) = build(quote(CodeBlock("x")))

        assertEquals("│ x", text.text)
        val style = text.paragraphStyles.single().item
        assertEquals(TextIndent(24.sp, 36.sp), style.textIndent)
    }

    @Test
    fun `bold, italic, underline and strikethrough set their span style`() {
        val (text, _) =
            build(
                Paragraph(
                    listOf(
                        styled(InlineStyle.Bold, Text("a")),
                        styled(InlineStyle.Italic, Text("b")),
                        styled(InlineStyle.Underline, Text("c")),
                        styled(InlineStyle.Strikethrough, Text("d")),
                    ),
                ),
            )

        assertEquals("abcd", text.text)
        assertEquals(
            listOf(
                AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.Bold), 0, 1),
                AnnotatedString.Range(SpanStyle(fontStyle = FontStyle.Italic), 1, 2),
                AnnotatedString.Range(SpanStyle(textDecoration = TextDecoration.Underline), 2, 3),
                AnnotatedString.Range(SpanStyle(textDecoration = TextDecoration.LineThrough), 3, 4),
            ),
            text.spanStyles,
        )
    }

    @Test
    fun `inline code takes the code face`() {
        val (text, _) = build(Paragraph(listOf(Text("run "), styled(InlineStyle.Code, Text("ls")))))

        assertEquals(
            listOf(AnnotatedString.Range(SpanStyle(fontFamily = FontFamily.Monospace), 4, 6)),
            text.spanStyles,
        )
    }

    @Test
    fun `nested styles both apply`() {
        val (text, _) =
            build(styled(InlineStyle.Bold, Text("a "), styled(InlineStyle.Italic, Text("b"))))

        assertEquals(
            listOf(
                AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.Bold), 0, 3),
                AnnotatedString.Range(SpanStyle(fontStyle = FontStyle.Italic), 2, 3),
            ),
            text.spanStyles,
        )
    }

    @Test
    fun `a block inside a styled run is written in place`() {
        val (text, _) =
            build(
                Paragraph(
                    listOf(
                        styled(
                            InlineStyle.Bold,
                            paragraph("a"),
                            bullet("b"),
                            quote(paragraph("c")),
                            Heading(1, listOf(Text("d"))),
                            CodeBlock("e"),
                        ),
                    ),
                ),
            )

        assertEquals("a• bcde", text.text)
    }

    @Test
    fun `a link inside a styled run stays clickable`() {
        val link = Link("https://x.example/a", listOf(Text("page")))

        val (text, _) = build(Paragraph(listOf(styled(InlineStyle.Bold, link))))

        assertEquals("page", text.text)
        linksIn(text).single().click()
        assertEquals(listOf<RichLink>(RichLink.Url("https://x.example/a")), clicks)
    }

    @Test
    fun `a line break becomes a newline`() {
        val (text, _) = build(Paragraph(listOf(Text("first"), LineBreak, Text("second"))))

        assertEquals("first\nsecond", text.text)
    }

    @Test
    fun `a paragraph next to loose content is separated by a blank line`() {
        val (before, _) = build(Text("loose"), Paragraph(listOf(Text("para"))))
        val (after, _) = build(Paragraph(listOf(Text("para"))), Text("loose"))

        assertEquals("loose\n\npara", before.text)
        assertEquals("para\n\nloose", after.text)
    }

    @Test
    fun `loose inline nodes are joined without a separator`() {
        val (text, _) = build(Text("a"), Text("b"))

        assertEquals("ab", text.text)
    }

    @Test
    fun `a link spans its children's text and reports the url`() {
        val (text, _) = build(Paragraph(listOf(Text("see "), Link("https://x.example/a", listOf(Text("the page"))))))

        assertEquals("see the page", text.text)
        val link = linksIn(text).single()
        assertEquals(4, link.start)
        assertEquals(12, link.end)
        link.click()
        assertEquals(listOf<RichLink>(RichLink.Url("https://x.example/a")), clicks)
    }

    @Test
    fun `a link is coloured with the link colour`() {
        val (text, _) = build(Link("https://x.example", listOf(Text("go"))))

        val style = (linksIn(text).single().item as LinkAnnotation.Clickable).styles
        assertEquals(linkColor, style?.style?.color)
    }

    @Test
    fun `a mention spans its text and reports the account`() {
        val (text, _) = build(Paragraph(listOf(Text("hi "), Mention("https://x.example/@lain", "@lain"))))

        assertEquals("hi @lain", text.text)
        val link = linksIn(text).single()
        assertEquals(3, link.start)
        assertEquals(8, link.end)
        link.click()
        assertEquals(listOf<RichLink>(RichLink.Mention("https://x.example/@lain", "@lain")), clicks)
    }

    @Test
    fun `a hashtag shows a leading hash and reports the tag`() {
        val (text, _) = build(Paragraph(listOf(Text("on "), Hashtag("wired", "https://x.example/tags/wired"))))

        assertEquals("on #wired", text.text)
        val link = linksIn(text).single()
        assertEquals(3, link.start)
        assertEquals(9, link.end)
        link.click()
        assertEquals(listOf<RichLink>(RichLink.Hashtag("wired", "https://x.example/tags/wired")), clicks)
    }

    @Test
    fun `an emoji becomes a placeholder with its image recorded`() {
        val (text, emojis) =
            build(
                Paragraph(
                    listOf(
                        Text("hi "),
                        Emoji("blobcat", "https://x.example/blobcat.png"),
                        Emoji("blobcat", "https://x.example/blobcat.png"),
                        Emoji("ghost", "https://x.example/ghost.png"),
                    ),
                ),
            )

        assertEquals("hi :blobcat::blobcat::ghost:", text.text)
        assertEquals(
            mapOf(
                "emoji:blobcat" to "https://x.example/blobcat.png",
                "emoji:ghost" to "https://x.example/ghost.png",
            ),
            emojis,
        )
        assertTrue(linksIn(text).isEmpty())
    }

    @Test
    fun `a link flattens everything inside it to text`() {
        val children =
            listOf(
                Text("a"),
                LineBreak,
                Mention("https://x.example/@m", "@m"),
                Hashtag("t", "https://x.example/tags/t"),
                Emoji("e", "https://x.example/e.png"),
                Paragraph(listOf(Text("p"))),
                Link("https://x.example/inner", listOf(Text("i"))),
            )

        val (text, emojis) = build(Link("https://x.example/outer", children))

        assertEquals("a\n@m#t:e:pi", text.text)
        assertEquals(1, linksIn(text).size)
        assertTrue(emojis.isEmpty())
    }
}
