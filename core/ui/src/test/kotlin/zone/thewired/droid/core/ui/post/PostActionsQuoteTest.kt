package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class PostActionsQuoteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()
    private val quoting = Capabilities(setOf(Capability.QuotePosting))

    private fun show(
        capabilities: Capabilities,
        post: Post = PostFixtures.post().copy(visibility = Visibility.Public),
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides capabilities) {
                    PostActions(post = post, onAction = { actions += it })
                }
            }
        }
    }

    @Test
    fun `shows no quote button without the capability`() {
        show(Capabilities.NONE)

        compose.onNodeWithContentDescription("quote").assertDoesNotExist()
    }

    @Test
    fun `shows no quote button on a followers only post`() {
        show(quoting, PostFixtures.post().copy(visibility = Visibility.FollowersOnly))

        compose.onNodeWithContentDescription("quote").assertDoesNotExist()
    }

    @Test
    fun `shows no quote button on a direct post`() {
        show(quoting, PostFixtures.post().copy(visibility = Visibility.Direct))

        compose.onNodeWithContentDescription("quote").assertDoesNotExist()
    }

    @Test
    fun `sends the quote action when quote is tapped on a public post`() {
        show(quoting)

        compose.onNodeWithContentDescription("quote").performClick()

        assertEquals(listOf<PostAction>(PostAction.Quote), actions)
    }

    @Test
    fun `quotes an unlisted post`() {
        show(quoting, PostFixtures.post().copy(visibility = Visibility.Unlisted))

        compose.onNodeWithContentDescription("quote").performClick()

        assertEquals(listOf<PostAction>(PostAction.Quote), actions)
    }
}
