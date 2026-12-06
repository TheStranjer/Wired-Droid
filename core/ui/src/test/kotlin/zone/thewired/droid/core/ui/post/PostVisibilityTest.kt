package zone.thewired.droid.core.ui.post

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostVisibilityTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val labels =
        mapOf(
            Visibility.Public to "public",
            Visibility.Unlisted to "unlisted",
            Visibility.FollowersOnly to "followers only",
            Visibility.Direct to "mentioned people only",
            Visibility.LocalOnly to "this server only",
        )

    @Test
    fun `every post card says who can see the post and the label cannot be tapped`() {
        var visibility by mutableStateOf(Visibility.Public)
        compose.setContent {
            WiredTheme {
                PostCard(
                    post = PostFixtures.post().copy(visibility = visibility),
                    now = PostFixtures.now,
                    onAction = {},
                )
            }
        }

        labels.forEach { (next, label) ->
            visibility = next
            compose.waitForIdle()
            compose.onNodeWithContentDescription(label, useUnmergedTree = true).assertExists().assertHasNoClickAction()
        }
    }

    @Test
    fun `maps each visibility to its glyph`() {
        assertEquals(Glyph.VisibilityPublic, Visibility.Public.glyph())
        assertEquals(Glyph.VisibilityUnlisted, Visibility.Unlisted.glyph())
        assertEquals(Glyph.VisibilityPrivate, Visibility.FollowersOnly.glyph())
        assertEquals(Glyph.VisibilityDirect, Visibility.Direct.glyph())
        assertEquals(Glyph.Home, Visibility.LocalOnly.glyph())
    }

    @Test
    fun `maps each visibility to its colour`() {
        val tints = mutableMapOf<Visibility, Color>()
        val expected = mutableMapOf<Visibility, Color>()
        compose.setContent {
            WiredTheme {
                Visibility.entries.forEach { tints[it] = it.tint() }
                expected[Visibility.Public] = WiredTheme.colors.visibilityPublic
                expected[Visibility.Unlisted] = WiredTheme.colors.visibilityUnlisted
                expected[Visibility.FollowersOnly] = WiredTheme.colors.visibilityFollowers
                expected[Visibility.LocalOnly] = WiredTheme.colors.visibilityLocal
                expected[Visibility.Direct] = WiredTheme.colors.visibilityDirect
            }
        }
        compose.waitForIdle()

        assertEquals(expected, tints)
        assertEquals(5, tints.size)
    }
}
