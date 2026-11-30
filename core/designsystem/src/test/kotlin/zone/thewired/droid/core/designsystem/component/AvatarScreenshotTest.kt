package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AvatarScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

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

    @Test
    fun `stays the same when its caller recomposes with the same inputs`() {
        var tick by mutableIntStateOf(0)
        var size by mutableStateOf(40.dp)
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    Avatar(url = null, contentDescription = "alice", modifier = Modifier, size = size)
                }
            }
        }
        tick++
        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("alice").assertWidthIsEqualTo(40.dp)

        size = 64.dp
        compose.onNodeWithContentDescription("alice").assertWidthIsEqualTo(64.dp)
    }
}
