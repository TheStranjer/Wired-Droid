package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import kotlin.test.assertTrue

/** The row under a post stays on one line, and keeps its counts audible, at any width. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w480dp-h1000dp")
class PostActionsFitTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val everything =
        Capabilities(setOf(Capability.QuotePosting, Capability.EmojiReactions, Capability.CustomEmojiReactions))

    private val counted: Post =
        PostFixtures.post().copy(
            visibility = Visibility.Public,
            repliesCount = 12,
            boostsCount = 34,
            quotesCount = 5,
            favouritesCount = 56,
        )

    private val uncounted: Post =
        counted.copy(repliesCount = 0, boostsCount = 0, quotesCount = null, favouritesCount = 0)

    private fun show(
        width: Dp,
        post: Post = counted,
    ) {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(LocalAccountCapabilities provides everything) {
                    Box(Modifier.width(width)) { PostActions(post = post, onAction = {}) }
                }
            }
        }
    }

    @Test
    fun `at 300dp every button and the visibility glyph share one line within the width`() {
        show(width = 300.dp)

        val names = listOf("public", "reply 12", "boost 34", "quote 5", "favourite 56", "react", "bookmark", "more")
        val bounds = names.map { compose.onNodeWithContentDescription(it).getUnclippedBoundsInRoot() }
        assertEquals(1, bounds.map { it.top }.distinct().size)
        assertTrue(bounds.last().right <= 300.dp)
    }

    @Test
    fun `at 300dp the counts are badged and still spoken`() {
        show(width = 300.dp)

        listOf("reply 12", "boost 34", "quote 5", "favourite 56").forEach {
            compose.onNodeWithContentDescription(it).assertExists()
        }
    }

    @Test
    fun `at 300dp buttons without counts are spoken bare`() {
        show(width = 300.dp, post = uncounted)

        listOf("reply", "boost", "quote", "favourite").forEach {
            compose.onNodeWithContentDescription(it).assertExists()
        }
    }

    @Test
    fun `at 480dp the counts sit beside the buttons and are spoken`() {
        show(width = 480.dp)

        listOf("reply 12", "boost 34", "quote 5", "favourite 56").forEach {
            compose.onNodeWithContentDescription(it).assertExists()
        }
    }
}
