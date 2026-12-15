package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** How the header of a post looks and reads with the `new` label. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PostHeaderScreenshotTest {
    /** Draws the header and reports what happened when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme the header is drawn in. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Puts the header of an edited post on screen, labelled where [isNew]. */
    private fun show(isNew: Boolean) {
        compose.setContent {
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    PostHeader(
                        post = PostFixtures.post().copy(editedAt = PostFixtures.now),
                        now = PostFixtures.now,
                        areAvatarsShown = true,
                        onAction = {},
                        isNew = isNew,
                    )
                }
            }
        }
    }

    @Test
    fun `draws the new label in every theme`() {
        show(isNew = true)
        compose.onNodeWithContentDescription("New since you last looked").assertIsDisplayed()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/PostHeaderNew_${next.name}.png")
        }
    }

    @Test
    fun `a post seen before has no label`() {
        show(isNew = false)
        compose.onNodeWithContentDescription("New since you last looked").assertDoesNotExist()
    }
}
