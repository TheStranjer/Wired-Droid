package zone.thewired.droid.core.ui.post

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QuoteBlockTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun show(quote: Quote) {
        compose.setContent {
            WiredTheme {
                QuoteBlock(quote = quote, now = PostFixtures.now, onAction = { actions += it })
            }
        }
    }

    private fun shown(post: Post = PostFixtures.quoted()) = show(Quote.Shown(post))

    @Test
    fun `shows the quoted author and text`() {
        shown()

        compose.onNodeWithContentDescription(":blob-cat:", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("@erin@wired.test", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("2m", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `tapping a shown quote opens the quoted post`() {
        shown()

        compose.onNodeWithContentDescription("quoting Erin :blob-cat:").performClick()

        assertEquals(listOf<PostAction>(PostAction.OpenQuoted(postId = "q1")), actions)
    }

    @Test
    fun `shows the warning instead of the text`() {
        shown(PostFixtures.quoted().copy(spoilerText = "spoilers ahead"))

        compose.onNodeWithText("spoilers ahead", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Quoted body", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `counts the quoted media`() {
        shown(PostFixtures.quoted().copy(media = PostFixtures.media(1)))

        compose.onNodeWithText("1 attachment", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `counts several quoted attachments`() {
        shown(PostFixtures.quoted().copy(media = PostFixtures.media(3)))

        compose.onNodeWithText("3 attachments", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a link in the quoted text opens it`() {
        shown(PostFixtures.quoted().copy(content = """<p>See <a href="https://x.example/p">this</a></p>"""))

        compose.onNodeWithText("See", substring = true, useUnmergedTree = true).performFirstLinkClick()

        assertEquals(listOf<PostAction>(PostAction.OpenLink(RichLink.Url("https://x.example/p"))), actions)
    }

    @Test
    fun `a pending quote says it waits and is not clickable`() {
        show(Quote.Pending)

        compose.onNodeWithText("quote waiting for the author’s approval").assertHasNoClickAction()
    }

    @Test
    fun `a removed quote says so and is not clickable`() {
        show(Quote.Removed)

        compose.onNodeWithText("the quoted post was removed").assertHasNoClickAction()
    }

    @Test
    fun `a hidden quote says so and is not clickable`() {
        show(Quote.Hidden)

        compose.onNodeWithText("the quoted post isn’t available").assertHasNoClickAction()
    }
}
