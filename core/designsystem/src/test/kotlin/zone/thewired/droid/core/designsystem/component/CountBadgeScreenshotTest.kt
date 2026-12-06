package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
class CountBadgeScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every size in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    CountBadge(count = 1)
                    CountBadge(count = 42)
                    CountBadge(count = 999)
                    CountBadge(count = 1000)
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `spells out 999 and says 999+ above it`() {
        compose.setContent {
            WiredTheme {
                Row {
                    CountBadge(count = 999)
                    CountBadge(count = 1000)
                }
            }
        }
        compose.onNodeWithText("999", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("999+", useUnmergedTree = true).assertExists()
    }
}
