package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.ui.richtext.RichLink
import kotlin.test.Test
import kotlin.test.assertEquals

/** The spoken form of [PostFixtures.listen]. */
private const val SPOKEN = "listened to bôa — Duvet"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListenLineTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun listening(listen: Scrobble = PostFixtures.listen): Post =
        PostFixtures.post().copy(authorListen = listen)

    private fun show(
        post: Post = listening(),
        theme: ThemeName = ThemeName.Wired,
    ) {
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostCard(post = post, now = PostFixtures.now, onAction = { actions += it })
                }
            }
        }
    }

    private fun capture(
        post: Post = listening(),
        theme: ThemeName = ThemeName.Wired,
    ) {
        show(post = post, theme = theme)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws a post with a listen in the wired theme`() = capture(theme = ThemeName.Wired)

    @Test
    fun `draws a post with a listen in the lain theme`() = capture(theme = ThemeName.Lain)

    @Test
    fun `draws a post with a listen in the bnet theme`() = capture(theme = ThemeName.Bnet)

    @Test
    fun `draws a listen without an artist`() = capture(listening(PostFixtures.listen.copy(artist = null)))

    @Test
    fun `shows the listen under the author`() {
        show()

        compose.onNodeWithText("♪ bôa — Duvet ·", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithText("5m", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `shows the title alone without an artist`() {
        show(listening(PostFixtures.listen.copy(artist = null)))

        compose.onNodeWithText("♪ Duvet ·", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `opens the listen's link`() {
        show()

        compose.onNodeWithContentDescription(SPOKEN).performClick()

        assertEquals(
            listOf<PostAction>(PostAction.OpenLink(RichLink.Url("https://music.example/duvet"))),
            actions,
        )
    }

    @Test
    fun `a listen without a link is plain text`() {
        show(listening(PostFixtures.listen.copy(externalLink = null)))

        compose.onNodeWithContentDescription(SPOKEN).assertHasNoClickAction()
    }

    @Test
    fun `shows no listen line without a listen`() {
        show(PostFixtures.post())

        compose.onAllNodes(hasText("♪", substring = true), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `the listen is at least 48dp tall when it opens a link`() {
        show()

        compose.onNodeWithContentDescription(SPOKEN).assertHeightIsAtLeast(48.dp)
    }
}
