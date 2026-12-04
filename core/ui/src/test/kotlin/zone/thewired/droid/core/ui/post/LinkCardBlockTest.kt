package zone.thewired.droid.core.ui.post

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LinkCardBlockTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private val opened = listOf<PostAction>(PostAction.OpenLink(RichLink.Url("https://example.org/article")))

    private fun show(
        post: Post,
        isMediaShown: Boolean = true,
    ) {
        compose.setContent {
            WiredTheme {
                PostCard(
                    post = post,
                    now = PostFixtures.now,
                    onAction = { actions += it },
                    isMediaShown = isMediaShown,
                )
            }
        }
    }

    private fun showCard(
        card: LinkCard = PostFixtures.card,
        isMediaShown: Boolean = true,
    ) = show(post = PostFixtures.post().copy(card = card), isMediaShown = isMediaShown)

    private fun hasClickLabel(label: String): SemanticsMatcher =
        SemanticsMatcher("has click label '$label'") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }

    @Test
    fun `draws the provider, title and description`() {
        showCard()

        compose.onNodeWithText("Example", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("An article", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("What it says", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `opens the link when tapped`() {
        showCard()

        compose.onNodeWithText("An article", useUnmergedTree = true).performClick()

        assertEquals(opened, actions)
    }

    @Test
    fun `opens the link when the image is tapped`() {
        showCard()

        compose.onNodeWithContentDescription("A chart").performClick()

        assertEquals(opened, actions)
    }

    @Test
    fun `names the box for accessibility`() {
        showCard()

        compose.onNode(hasClickLabel("open link: An article")).assertExists()
    }

    @Test
    fun `names a card without a title by its address`() {
        showCard(PostFixtures.card.copy(title = ""))

        compose.onNode(hasClickLabel("open link: https://example.org/article")).assertExists()
        compose.onNodeWithText("What it says", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `draws a card with only a title`() {
        showCard(PostFixtures.card.copy(description = "", providerName = null))

        compose.onNodeWithText("An article", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("What it says", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Example", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `shows the image when media are shown`() {
        showCard()

        compose.onNodeWithContentDescription("A chart").assertIsDisplayed()
    }

    @Test
    fun `hides the image when media are not`() {
        showCard(isMediaShown = false)

        compose.onNodeWithContentDescription("A chart").assertDoesNotExist()
        compose.onNodeWithText("An article", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `draws no image without one`() {
        showCard(PostFixtures.card.copy(imageUrl = null))

        compose.onNodeWithContentDescription("A chart").assertDoesNotExist()
        compose.onNodeWithText("An article", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `covers the image of a sensitive post`() {
        show(PostFixtures.post().copy(isSensitive = true, card = PostFixtures.card))

        compose.onNodeWithText("sensitive · tap to show", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("A chart").assertDoesNotExist()
    }

    @Test
    fun `draws no card without text`() {
        showCard(PostFixtures.card.copy(title = "", description = ""))

        compose.onNodeWithText("Example", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("A chart").assertDoesNotExist()
    }

    @Test
    fun `hides the card behind a content warning`() {
        show(PostFixtures.post().copy(spoilerText = "spoilers", card = PostFixtures.card))

        compose.onNodeWithText("An article", useUnmergedTree = true).assertDoesNotExist()

        compose.onNodeWithContentDescription("show").performClick()

        compose.onNodeWithText("An article", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `draws no card when the post has none`() {
        show(PostFixtures.post())

        compose.onNodeWithText("An article", useUnmergedTree = true).assertDoesNotExist()
    }
}
