package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BracketButtonScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `draws every state in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    BracketButton(label = "like", onClick = {})
                    BracketButton(label = "like", onClick = {}, count = 3)
                    BracketButton(label = "like", onClick = {}, isActive = true)
                    BracketButton(label = "like", onClick = {}, count = 3, isActive = true)
                    BracketButton(label = "like", onClick = {}, enabled = false)
                    BracketButton(label = "like", onClick = {}, count = 3, enabled = false)
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `calls onClick when clicked`() {
        var clicks = 0
        compose.setContent { WiredTheme { BracketButton(label = "boost", onClick = { clicks++ }) } }
        compose.onNodeWithContentDescription("boost").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `does not call onClick when disabled`() {
        var clicks = 0
        compose.setContent {
            WiredTheme { BracketButton(label = "boost", onClick = { clicks++ }, enabled = false) }
        }
        compose.onNodeWithContentDescription("boost").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `announces the label with the count and the selected state`() {
        compose.setContent {
            WiredTheme {
                Row {
                    BracketButton(label = "like", onClick = {}, count = 3, isActive = true)
                    BracketButton(label = "boost", onClick = {}, count = 0)
                }
            }
        }
        compose.onNodeWithContentDescription("like 3").assertHasClickAction().assertIsSelected()
        compose.onNodeWithContentDescription("boost").assertIsNotSelected()
    }

    @Test
    fun `keeps a touch target of 48dp`() {
        compose.setContent { WiredTheme { BracketButton(label = "x", onClick = {}) } }
        compose.onNodeWithContentDescription("x").assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `shows the count the caller updates`() {
        compose.setContent {
            WiredTheme {
                var count by remember { mutableIntStateOf(1) }
                BracketButton(label = "like", onClick = { count++ }, count = count)
            }
        }
        compose.onNodeWithContentDescription("like 1").performClick()
        compose.onNodeWithContentDescription("like 2").assertHasClickAction()
    }
}
