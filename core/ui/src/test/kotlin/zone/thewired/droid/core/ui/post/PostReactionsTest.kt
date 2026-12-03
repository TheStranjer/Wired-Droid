package zone.thewired.droid.core.ui.post

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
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
    fun `long pressing a chip asks who reacted instead of toggling`() {
        show(Reaction(emoji = "👍", url = null, count = 2, isMine = false))

        compose.onNodeWithContentDescription("👍, 2").performTouchInput { longClick() }

        assertEquals(listOf<PostAction>(PostAction.OpenEngagement(EngagementKind.Reactions)), actions)
    }

    @Test
    fun `names the long press of a chip for screen readers`() {
        show(Reaction(emoji = "👍", url = null, count = 2, isMine = false))

        compose.onNodeWithContentDescription("👍, 2").assert(
            SemanticsMatcher("long click is labelled 'who reacted'") {
                it.config.getOrNull(SemanticsActions.OnLongClick)?.label == "who reacted"
            },
        )
    }

    @Test
    fun `draws a custom chip as an inline image`() {
        show(Reaction(emoji = "wiredcat", url = url, count = 2, isMine = false))

        compose.onNodeWithContentDescription(":wiredcat:", useUnmergedTree = true).assertExists()
        compose.onNode(hasText("wiredcat 2"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `draws a remote custom chip as an inline image and names it without the host`() {
        show(Reaction(emoji = "foxtan@poster.place", url = url, count = 3, isMine = false))

        compose.onNodeWithContentDescription(":foxtan@poster.place:", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("foxtan, 3").assertExists()
        // The merged tree: the unmerged text node keeps the shortcode as the image's alternate text.
        compose.onNode(hasText("foxtan@poster.place", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `tapping a remote custom chip toggles it by its full name`() {
        show(Reaction(emoji = "foxtan@poster.place", url = url, count = 3, isMine = false))

        compose.onNodeWithContentDescription("foxtan, 3").performClick()

        assertEquals(
            listOf<PostAction>(PostAction.ToggleReaction(emoji = "foxtan@poster.place", url = url)),
            actions,
        )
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
