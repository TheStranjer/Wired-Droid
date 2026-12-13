package zone.thewired.droid.core.ui.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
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
import androidx.compose.material3.Text as Label

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RichTextTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val clicks = mutableListOf<RichLink>()

    private val post: List<RichNode> =
        listOf(
            Paragraph(
                listOf(
                    Text("Hi "),
                    Mention("https://x.example/@lain", "@lain"),
                    Text(" read "),
                    Link("https://x.example/post", listOf(Text("this page"))),
                    Text(" about "),
                    Hashtag("wired", "https://x.example/tags/wired"),
                    Text(" "),
                    Emoji("blobcat", "https://x.example/blobcat.png"),
                ),
            ),
            Paragraph(listOf(Text("second"), LineBreak, Text("line"))),
        )

    private fun show(nodes: List<RichNode> = post) {
        compose.setContent {
            WiredTheme {
                RichText(content = RichContent(nodes), onLinkClick = { clicks += it })
            }
        }
    }

    private fun clickLink(
        text: String,
        tag: String,
    ) {
        show()
        compose.onNodeWithText(text, substring = true).performFirstLinkClick {
            (it.item as? LinkAnnotation.Clickable)?.tag == tag
        }
    }

    /** Draws [nodes] once in every theme, one above the other, and captures the screenshot. */
    private fun captureInEveryTheme(nodes: List<RichNode>) {
        compose.setContent {
            Column {
                ThemeName.entries.forEach { theme ->
                    WiredTheme(theme) {
                        Box(Modifier.background(WiredTheme.colors.background).padding(16.dp)) {
                            RichText(content = RichContent(nodes), onLinkClick = {})
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    /** A run holding [child], set in [style]. */
    private fun styled(
        style: InlineStyle,
        child: RichNode,
    ): Styled = Styled(style, listOf(child))

    /** A quote holding [children]. */
    private fun quote(vararg children: RichNode): Quote = Quote(children.toList())

    /** A list item holding [text], [depth] lists deep behind [marker]. */
    private fun item(
        text: String,
        depth: Int = 1,
        marker: ListMarker = ListMarker.Bullet,
    ): ListItem = ListItem(depth, marker, listOf(Text(text)))

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a flat bullet list`() {
        captureInEveryTheme(
            listOf(
                Paragraph(listOf(Text("Things to pack:"))),
                item("a modem"),
                item("a spare cable"),
                item("the good headphones"),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a nested list`() {
        captureInEveryTheme(
            listOf(
                item("protocols"),
                item("the fediverse", depth = 2),
                item("matrix", depth = 2),
                item("servers"),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws an ordered list`() {
        captureInEveryTheme(
            listOf(
                item("open the terminal", marker = ListMarker.Number(1)),
                item("dial in", marker = ListMarker.Number(2)),
                item("log off", marker = ListMarker.Number(10)),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a long item that wraps`() {
        captureInEveryTheme(
            listOf(
                ListItem(
                    1,
                    ListMarker.Bullet,
                    listOf(
                        Text("Ask "),
                        Mention("https://x.example/@lain", "@lain"),
                        Text(" why the old relay keeps dropping packets after midnight, then read "),
                        Link("https://x.example/notes", listOf(Text("the notes from last week"))),
                        Text(" before touching anything, because the fix is rarely where the error shows up."),
                    ),
                ),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a quote`() {
        captureInEveryTheme(
            listOf(
                Paragraph(listOf(Text("Someone wrote:"))),
                quote(
                    Paragraph(listOf(Text("No matter where you go, everyone is connected."))),
                    Paragraph(listOf(Text("Close the world, open the nExt."))),
                ),
                Paragraph(listOf(Text("I keep coming back to it."))),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a quote holding a list`() {
        captureInEveryTheme(
            listOf(
                quote(
                    Paragraph(listOf(Text("Things to pack:"))),
                    item("a modem"),
                    item("the longest spare cable you own, the one that reaches from the desk to the hallway"),
                    item("the grey one", depth = 2),
                ),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a nested quote`() {
        captureInEveryTheme(
            listOf(
                quote(
                    Paragraph(listOf(Text("you said"))),
                    quote(Paragraph(listOf(Text("the relay only drops packets after midnight, never before")))),
                    Paragraph(listOf(Text("and it did it again."))),
                ),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws headings`() {
        captureInEveryTheme(
            listOf(
                Heading(1, listOf(Text("The Wired"))),
                Heading(2, listOf(Text("Layer 07"))),
                Heading(3, listOf(Text("Protocols"))),
                Paragraph(listOf(Text("Everyone is connected."))),
            ),
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp")
    fun `draws a code block`() {
        val code =
            listOf(
                "fun dial(host: String) {",
                "    val line = open(host)",
                "    if (line.isBusy) {",
                "        retry(line, after = backoff(attempts = line.attempts, ceiling = MAXIMUM_WAIT_SECONDS))",
                "    }",
            ).joinToString(separator = "\n")
        captureInEveryTheme(
            listOf(
                Paragraph(listOf(Text("The part that dials:"))),
                CodeBlock(code),
                Paragraph(listOf(Text("It never gives up."))),
            ),
        )
    }

    @Test
    fun `clicking a mention reports the mention`() {
        clickLink("Hi @lain", "@lain")

        assertEquals(listOf<RichLink>(RichLink.Mention("https://x.example/@lain", "@lain")), clicks)
    }

    @Test
    fun `clicking a link reports the url`() {
        clickLink("this page", "this page")

        assertEquals(listOf<RichLink>(RichLink.Url("https://x.example/post")), clicks)
    }

    @Test
    fun `clicking a hashtag reports the tag`() {
        clickLink("#wired", "#wired")

        assertEquals(listOf<RichLink>(RichLink.Hashtag("wired", "https://x.example/tags/wired")), clicks)
    }

    @Test
    fun `shows the hashtag with a leading hash`() {
        show()

        compose.onNodeWithText("#wired", substring = true).assertIsDisplayed()
    }

    @Test
    fun `shows the paragraphs of a post`() {
        show()

        compose.onNodeWithText("second\nline", substring = true).assertIsDisplayed()
    }

    @Test
    fun `redraws only when its caller recomposes or the content changes`() {
        var tick by mutableIntStateOf(0)
        var content by mutableStateOf(RichContent(listOf(Paragraph(listOf(Text("first"))))))
        val onLinkClick: (RichLink) -> Unit = {}
        compose.setContent {
            WiredTheme {
                Column {
                    Label(text = "tick $tick")
                    RichText(
                        content = content,
                        onLinkClick = onLinkClick,
                        modifier = Modifier,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        tick++
        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithText("first").assertIsDisplayed()

        content = RichContent(listOf(Paragraph(listOf(Text("second")))))
        compose.onNodeWithText("second").assertIsDisplayed()
    }

    @Test
    fun `draws nothing for an empty post`() {
        show(emptyList())

        compose.onRoot().assertExists()
    }

    @Test
    fun `draws styled text`() {
        val nodes =
            listOf(
                Paragraph(
                    listOf(
                        styled(InlineStyle.Bold, Text("bold")),
                        Text(" "),
                        styled(InlineStyle.Italic, Text("italic")),
                        Text(" "),
                        styled(InlineStyle.Underline, Text("underlined")),
                        Text(" "),
                        styled(InlineStyle.Strikethrough, Text("struck")),
                        Text(" "),
                        styled(InlineStyle.Bold, styled(InlineStyle.Italic, Text("bold italic"))),
                        Text(" "),
                        styled(InlineStyle.Code, Text("ls -la ~/wired")),
                    ),
                ),
            )
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background).padding(16.dp)) {
                    RichText(content = RichContent(nodes), onLinkClick = {})
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a post with every kind of node`() {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background).padding(16.dp)) {
                    RichText(content = RichContent(post), onLinkClick = {})
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
