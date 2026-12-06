package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test

/** Counts that light a glyph, and the reader's own marks, in the row under a post. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class PostActionsLitTest {
    @get:Rule
    val compose = WiredComposeRule()

    private fun show(
        post: Post,
        capabilities: Capabilities = Capabilities.NONE,
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    PostActions(post = post, onAction = {})
                }
            }
        }
    }

    private fun post(
        isFavourited: Boolean = false,
        isBoosted: Boolean = false,
        isBookmarked: Boolean = false,
        quotesCount: Int? = null,
    ): Post =
        PostFixtures.post().copy(
            favouritesCount = 2,
            boostsCount = 5,
            quotesCount = quotesCount,
            isFavourited = isFavourited,
            isBoosted = isBoosted,
            isBookmarked = isBookmarked,
        )

    @Test
    fun `a lit favourite is not selected and shows its count`() {
        show(post())

        compose.onNodeWithContentDescription("favourite 2").assertIsNotSelected()
    }

    @Test
    fun `the readers own favourite is selected`() {
        show(post(isFavourited = true))

        compose.onNodeWithContentDescription("favourite 2").assertIsSelected()
    }

    @Test
    fun `a lit boost is not selected and shows its count`() {
        show(post())

        compose.onNodeWithContentDescription("boost 5").assertIsNotSelected()
    }

    @Test
    fun `the readers own boost is selected`() {
        show(post(isBoosted = true))

        compose.onNodeWithContentDescription("boost 5").assertIsSelected()
    }

    @Test
    fun `a bookmarked post's bookmark is selected`() {
        show(post(isBookmarked = true))

        compose.onNodeWithContentDescription("bookmark").assertIsSelected()
    }

    @Test
    fun `an unbookmarked post's bookmark is not selected`() {
        show(post())

        compose.onNodeWithContentDescription("bookmark").assertIsNotSelected()
    }

    @Test
    fun `quote is spoken with its count`() {
        show(post(quotesCount = 4), Capabilities(setOf(Capability.QuotePosting)))

        compose.onNodeWithContentDescription("quote 4").assertExists()
    }

    @Test
    fun `quote is spoken bare when the server does not count quotes`() {
        show(post(quotesCount = null), Capabilities(setOf(Capability.QuotePosting)))

        compose.onNodeWithContentDescription("quote").assertExists()
    }

    @Test
    fun `quote with a zero count is spoken bare`() {
        show(post(quotesCount = 0), Capabilities(setOf(Capability.QuotePosting)))

        compose.onNodeWithContentDescription("quote").assertExists()
    }
}
