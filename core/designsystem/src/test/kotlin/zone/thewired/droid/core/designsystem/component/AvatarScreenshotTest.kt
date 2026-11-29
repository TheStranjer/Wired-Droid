package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AvatarScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `draws the placeholder in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    Avatar(url = null, contentDescription = null)
                    Avatar(url = null, contentDescription = null, size = 64.dp)
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `is 40dp square by default`() {
        compose.setContent { WiredTheme { Avatar(url = null, contentDescription = "alice") } }
        compose
            .onNodeWithContentDescription("alice")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun `takes the requested size`() {
        compose.setContent { WiredTheme { Avatar(url = null, contentDescription = "alice", size = 64.dp) } }
        compose.onNodeWithContentDescription("alice").assertWidthIsEqualTo(64.dp).assertHeightIsEqualTo(64.dp)
    }

    @Test
    fun `accepts a url whose image cannot load`() {
        compose.setContent {
            WiredTheme { Avatar(url = "https://example.invalid/a.png", contentDescription = "alice") }
        }
        compose.onNodeWithContentDescription("alice").assertIsDisplayed()
    }
}
