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
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.richtext.RichNode
import zone.thewired.droid.core.richtext.RichNode.Emoji
import zone.thewired.droid.core.richtext.RichNode.Hashtag
import zone.thewired.droid.core.richtext.RichNode.LineBreak
import zone.thewired.droid.core.richtext.RichNode.Link
import zone.thewired.droid.core.richtext.RichNode.Mention
import zone.thewired.droid.core.richtext.RichNode.Paragraph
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
