package zone.thewired.droid.core.richtext

import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.Hashtag
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.ListItem
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Paragraph
import zone.thewired.droid.core.richtext.RichNode.Text
import kotlin.test.Test
import kotlin.test.assertEquals

class RichTextParserTest {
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
    fun `parses a post with a mention, a hashtag, an emoji and two paragraphs`() {
        val html =
            """<p>Hi <span class="h-card">""" +
                """<a href="https://x.example/@lain" class="u-url mention">@<span>lain</span></a></span> """ +
                """<a href="https://x.example/tags/wired" class="mention hashtag" rel="tag">""" +
                """#<span>wired</span></a> :blobcat:</p>""" +
                """<p>second<br>line</p>"""
        assertEquals(
            listOf(
                paragraph(
                    Text("Hi "),
                    Mention("https://x.example/@lain", "@lain"),
                    Text(" "),
                    Hashtag("wired", "https://x.example/tags/wired"),
                    Text(" "),
                    Emoji("blobcat", "https://x.example/emoji/blobcat.png"),
                ),
                paragraph(Text("second"), LineBreak, Text("line")),
            ),
            parse(html),
        )
    }

    @Test
    fun `turns each paragraph into a Paragraph`() {
        assertEquals(listOf(paragraph(Text("one")), paragraph(Text("two"))), parse("<p>one</p>\n<p>two</p>"))
    }

    @Test
    fun `turns a br into a LineBreak and drops the spaces around it`() {
        assertEquals(
            listOf(paragraph(Text("a"), LineBreak, Text("b"))),
            parse("<p>a <br> b</p>"),
        )
    }

    @Test
    fun `keeps a web link with its content`() {
        assertEquals(
            listOf(paragraph(Link("https://e.example/a", listOf(Text("a b"))))),
            parse("""<p><a href="https://e.example/a" rel="nofollow noopener">a <b>b</b></a></p>"""),
        )
    }

    @Test
    fun `accepts http and https in any case`() {
        assertEquals(
            listOf(
                paragraph(Link("HTTP://e.example", listOf(Text("x"))), Link("https://e.example", listOf(Text("y")))),
            ),
            parse("""<p><a href="HTTP://e.example">x</a><a href=" https://e.example ">y</a></p>"""),
        )
    }

    @Test
    fun `keeps the space before a link's content`() {
        assertEquals(
            listOf(paragraph(Text("see"), Link("https://e.example", listOf(Text(" link"))))),
            parse("""<p>see<a href="https://e.example"> link</a></p>"""),
        )
    }

    @Test
    fun `drops the invisible spans of a link and ends the ellipsis span with an ellipsis`() {
        val html =
            """<p><a href="https://example.com/a/b/c" rel="nofollow noopener">""" +
                """<span class="invisible">https://</span><span class="ellipsis">example.com/a/b</span>""" +
                """<span class="invisible">/c</span></a></p>"""
        assertEquals(
            listOf(paragraph(Link("https://example.com/a/b/c", listOf(Text("example.com/a/b…"))))),
            parse(html),
        )
    }

    @Test
    fun `reduces a javascript link to its text`() {
        assertEquals(
            listOf(paragraph(Text("click"))),
            parse("""<p><a href="javascript:alert(1)">click</a></p>"""),
        )
    }

    @Test
    fun `reduces a data link to its text`() {
        assertEquals(
            listOf(paragraph(Text("click"))),
            parse("""<p><a href="data:text/html,x">click</a></p>"""),
        )
    }

    @Test
    fun `reduces a link without href to its text`() {
        assertEquals(listOf(paragraph(Text("click"))), parse("<p><a>click</a></p>"))
    }

    @Test
    fun `reduces a link with another scheme to its content`() {
        assertEquals(
            listOf(paragraph(Text("a "), Emoji("blobcat", "https://x.example/emoji/blobcat.png"))),
            parse("""<p><a href="ftp://e.example/x">a :blobcat:</a></p>"""),
        )
    }

    @Test
    fun `reads a mention from its class`() {
        assertEquals(
            listOf(paragraph(Mention("https://x.example/@lain", "@lain"))),
            parse("""<p><a href="https://x.example/@lain" class="mention">@lain</a></p>"""),
        )
    }

    @Test
    fun `reads a mention from the h-card around it`() {
        assertEquals(
            listOf(paragraph(Mention("https://x.example/@lain", "@lain"))),
            parse("""<p><span class="h-card"><a href="https://x.example/@lain">@<span>lain</span></a></span></p>"""),
        )
    }

    @Test
    fun `reads a hashtag from its class`() {
        assertEquals(
            listOf(paragraph(Hashtag("wired", "https://x.example/tags/wired"))),
            parse("""<p><a href="https://x.example/tags/wired" class="hashtag">#wired</a></p>"""),
        )
    }

    @Test
    fun `reads a hashtag from its rel`() {
        assertEquals(
            listOf(paragraph(Hashtag("wired", "https://x.example/tags/wired"))),
            parse("""<p><a href="https://x.example/tags/wired" rel="nofollow Tag">#wired</a></p>"""),
        )
    }

    @Test
    fun `keeps a mention or hashtag only with a web address`() {
        assertEquals(
            listOf(paragraph(Text("@lain#wired"))),
            parse(
                """<p><a href="javascript:x" class="mention">@lain</a>""" +
                    """<a href="data:x" class="hashtag">#wired</a></p>""",
            ),
        )
    }

    @Test
    fun `drops a trailing space after a mention`() {
        assertEquals(
            listOf(paragraph(Mention("https://x.example/@lain", "@lain"))),
            parse("""<p><a href="https://x.example/@lain" class="mention">@lain</a> </p>"""),
        )
    }

    @Test
    fun `splits known emoji out of text and leaves unknown shortcodes as text`() {
        assertEquals(
            listOf(
                paragraph(
                    Text("a "),
                    Emoji("blobcat", "https://x.example/emoji/blobcat.png"),
                    Emoji("blobcat", "https://x.example/emoji/blobcat.png"),
                    Text(" :unknown: b"),
                ),
            ),
            parse("<p>a :blobcat::blobcat: :unknown: b</p>"),
        )
    }

    @Test
    fun `finds an emoji right after an unknown shortcode`() {
        assertEquals(
            listOf(paragraph(Text("a:b"), Emoji("blobcat", "https://x.example/emoji/blobcat.png"))),
            parse("<p>a:b:blobcat:</p>"),
        )
    }

    @Test
    fun `drops script, style, img, iframe, object, svg, video, audio and comments with their contents`() {
        val html =
            """<p>a<script>alert(1)</script><style>p{color:red}</style><img src="https://e.example/i.png" alt="i">""" +
                """<iframe src="https://e.example">frame</iframe><object>obj</object><svg><text>svg</text></svg>""" +
                """<video>vid</video><audio>aud</audio><!-- comment -->b</p>"""
        assertEquals(listOf(paragraph(Text("ab"))), parse(html))
    }

    @Test
    fun `drops unknown elements with their contents`() {
        assertEquals(listOf(paragraph(Text("ab"))), parse("a<div>hidden</div><marquee>x</marquee>b"))
    }

    @Test
    fun `flattens nested formatting into its text`() {
        assertEquals(
            listOf(paragraph(Text("a b c defg"))),
            parse("<p><strong>a <em>b <u>c</u></em></strong> <del>d</del><s>e</s><b>f</b><i>g</i></p>"),
        )
    }

    @Test
    fun `keeps whitespace inside code and pre`() {
        assertEquals(
            listOf(paragraph(Text("x a  b y"))),
            parse("<p>x   <code>a  b</code>  y</p>"),
        )
        assertEquals(listOf(paragraph(Text("a  b\n  c"))), parse("<pre><code>a  b\n  c</code></pre>"))
    }

    @Test
    fun `turns blockquotes and headings into paragraphs`() {
        assertEquals(
            listOf(
                paragraph(Text("Title")),
                item(1, ListMarker.Bullet, Text("one")),
                item(1, ListMarker.Bullet, Text("two")),
                paragraph(Text("quote")),
            ),
            parse("<h1>Title</h1><ul><li>one</li><li>two</li></ul><blockquote>quote</blockquote>"),
        )
    }

    @Test
    fun `turns the paragraphs inside a blockquote into paragraphs`() {
        assertEquals(
            listOf(paragraph(Text("a")), paragraph(Text("b"))),
            parse("<blockquote><p>a</p><p>b</p></blockquote>"),
        )
    }

    @Test
    fun `collapses whitespace the way HTML does`() {
        assertEquals(listOf(paragraph(Text("a b c"))), parse("<p>a \n\t  b   <b> c</b> </p>"))
        assertEquals(listOf(paragraph(Text("hi"))), parse("<p>  hi</p>"))
    }

    @Test
    fun `does not collapse no-break spaces`() {
        assertEquals(listOf(paragraph(Text("a  b"))), parse("<p>a&nbsp;&nbsp;b</p>"))
    }

    @Test
    fun `never turns text into markup`() {
        assertEquals(listOf(paragraph(Text("<b>x</b> &"))), parse("<p>&lt;b&gt;x&lt;/b&gt; &amp;</p>"))
    }

    @Test
    fun `returns nothing for empty input`() {
        assertEquals(emptyList(), parse(""))
        assertEquals(emptyList(), parse("   \n "))
    }

    @Test
    fun `removes empty paragraphs and empty text`() {
        assertEquals(emptyList(), parse("<p></p><p> </p><p><span></span></p>"))
    }

    @Test
    fun `wraps text outside paragraphs, one paragraph per run between blocks`() {
        assertEquals(
            listOf(
                paragraph(Text("Hello world")),
                paragraph(Text("para")),
                paragraph(Text("tail"), LineBreak, Text("more")),
            ),
            parse("Hello <b>world</b><p>para</p>tail<br>more"),
        )
    }

    @Test
    fun `keeps a block inside a link as part of the link`() {
        assertEquals(
            listOf(paragraph(Link("https://e.example", listOf(Text("xy"))))),
            parse("""<a href="https://e.example"><p>x</p>y</a>"""),
        )
    }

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

    @Test
    fun `drops elements nested too deeply`() {
        val deep = "<span>".repeat(100) + "x" + "</span>".repeat(100)
        val shallow = "<span>".repeat(10) + "x" + "</span>".repeat(10)
        assertEquals(emptyList(), parse(deep))
        assertEquals(listOf(paragraph(Text("x"))), parse(shallow))
    }
}
