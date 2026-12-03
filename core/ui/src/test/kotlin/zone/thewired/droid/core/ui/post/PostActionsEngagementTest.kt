package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** Long presses on the buttons under a post that ask who did it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp")
class PostActionsEngagementTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions = mutableListOf<PostAction>()

    private fun show() {
        compose.setContent {
            WiredTheme {
                CompositionLocalProvider(
                    LocalAccountCapabilities provides Capabilities(setOf(Capability.QuotePosting)),
                ) {
                    PostActions(
                        post = PostFixtures.post().copy(visibility = Visibility.Public),
                        onAction = { actions += it },
                    )
                }
            }
        }
    }

    private fun longPress(button: String) {
        compose.onNodeWithContentDescription(button).performTouchInput { longClick() }
    }

    private fun assertLongClickLabel(
        button: String,
        label: String,
    ) {
        compose.onNodeWithContentDescription(button).assert(
            SemanticsMatcher("long click is labelled '$label'") {
                it.config.getOrNull(SemanticsActions.OnLongClick)?.label == label
            },
        )
    }

    @Test
    fun `long pressing boost asks who boosted`() {
        show()

        longPress("boost 3")

        assertEquals(listOf<PostAction>(PostAction.OpenEngagement(EngagementKind.Boosts)), actions)
    }

    @Test
    fun `long pressing favourite asks who favourited`() {
        show()

        longPress("favourite 4")

        assertEquals(listOf<PostAction>(PostAction.OpenEngagement(EngagementKind.Favourites)), actions)
    }

    @Test
    fun `long pressing quote asks who quoted`() {
        show()

        longPress("quote")

        assertEquals(listOf<PostAction>(PostAction.OpenEngagement(EngagementKind.Quotes)), actions)
    }

    @Test
    fun `names the long press actions for screen readers`() {
        show()

        assertLongClickLabel(button = "boost 3", label = "who boosted")
        assertLongClickLabel(button = "favourite 4", label = "who favourited")
        assertLongClickLabel(button = "quote", label = "who quoted")
    }

    @Test
    fun `tapping boost and favourite still toggles`() {
        show()

        compose.onNodeWithContentDescription("boost 3").performClick()
        compose.onNodeWithContentDescription("favourite 4").performClick()

        assertEquals(listOf(PostAction.ToggleBoost, PostAction.ToggleFavourite), actions)
    }
}
