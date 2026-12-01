package zone.thewired.droid.core.ui.post

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Reaction
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostReactionsTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()
    private val url = "https://wired.test/wiredcat.png"

    private fun show(vararg reactions: Reaction) {
        compose.setContent {
            WiredTheme {
                PostReactions(
                    post = PostFixtures.post().copy(reactions = reactions.toList()),
                    onAction = { actions += it },
                )
            }
        }
    }

    @Test
    fun `tapping a unicode chip toggles that emoji`() {
        show(Reaction(emoji = "👍", url = null, count = 2, isMine = false))

        compose.onNodeWithContentDescription("👍, 2").performClick()

        assertEquals(listOf<PostAction>(PostAction.ToggleReaction(emoji = "👍", url = null)), actions)
    }

    @Test
    fun `tapping a custom chip toggles that emoji with its image`() {
        show(Reaction(emoji = "wiredcat", url = url, count = 2, isMine = false))

        compose.onNodeWithContentDescription("wiredcat, 2").performClick()

        assertEquals(listOf<PostAction>(PostAction.ToggleReaction(emoji = "wiredcat", url = url)), actions)
    }

    @Test
    fun `draws a custom chip as an inline image`() {
        show(Reaction(emoji = "wiredcat", url = url, count = 2, isMine = false))

        compose.onNodeWithContentDescription(":wiredcat:", useUnmergedTree = true).assertExists()
        compose.onNode(hasText("wiredcat 2"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `marks the chip of the reader as selected`() {
        show(
            Reaction(emoji = "👍", url = null, count = 2, isMine = true),
            Reaction(emoji = "🔥", url = null, count = 1, isMine = false),
        )

        compose.onNodeWithContentDescription("👍, 2").assertIsSelected()
        compose.onNodeWithContentDescription("🔥, 1").assertIsNotSelected()
    }

    @Test
    fun `makes every chip at least 48dp tall`() {
        show(Reaction(emoji = "👍", url = null, count = 2, isMine = false))

        compose.onNodeWithContentDescription("👍, 2").assertHeightIsAtLeast(48.dp)
    }
}
