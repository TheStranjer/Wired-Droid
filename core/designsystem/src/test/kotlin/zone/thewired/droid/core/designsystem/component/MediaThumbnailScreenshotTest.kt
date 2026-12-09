package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val COVER_TEXT = "sensitive · tap to show"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaThumbnailScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws covered and plain thumbnails in every theme`() {
        compose.setContent {
            EveryTheme {
                Row {
                    MediaThumbnail(
                        previewUrl = null,
                        description = "a cat",
                        isSensitive = true,
                        onClick = {},
                        modifier = Modifier.size(96.dp),
                    )
                    MediaThumbnail(
                        previewUrl = null,
                        description = "a cat",
                        isSensitive = false,
                        onClick = {},
                        modifier = Modifier.size(96.dp),
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `reveals a sensitive thumbnail on the first tap and clicks on the second`() {
        var clicks = 0
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = "a cat",
                    isSensitive = true,
                    onClick = { clicks++ },
                    modifier = Modifier.size(96.dp),
                )
            }
        }
        compose.onNodeWithText(COVER_TEXT).assertIsDisplayed()

        compose.onNode(hasClickAction()).performClick()
        compose.onNodeWithText(COVER_TEXT).assertDoesNotExist()
        assertEquals(0, clicks)

        compose.onNode(hasClickAction()).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `does not announce the description while covered`() {
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = "a cat",
                    isSensitive = true,
                    onClick = {},
                    modifier = Modifier.size(96.dp),
                )
            }
        }
        compose.onNodeWithContentDescription("a cat").assertDoesNotExist()
    }

    @Test
    fun `clicks straight away when not sensitive`() {
        var clicks = 0
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = "a cat",
                    isSensitive = false,
                    onClick = { clicks++ },
                    modifier = Modifier.size(96.dp),
                )
            }
        }
        compose.onNodeWithText(COVER_TEXT).assertDoesNotExist()
        compose.onNodeWithContentDescription("a cat").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `falls back to a placeholder description`() {
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = null,
                    isSensitive = false,
                    onClick = {},
                    modifier = Modifier.size(96.dp),
                )
            }
        }
        compose.onNodeWithContentDescription("no description").assertIsDisplayed()
    }

    @Test
    fun `stays the same when its caller recomposes with the same inputs`() {
        var tick by mutableIntStateOf(0)
        var description by mutableStateOf("a cat")
        compose.setContent {
            WiredTheme {
                Column {
                    Text(text = "tick $tick")
                    MediaThumbnail(
                        previewUrl = null,
                        description = description,
                        isSensitive = false,
                        onClick = {},
                        modifier = Modifier.size(96.dp),
                    )
                }
            }
        }
        tick++
        compose.onNodeWithText("tick 1").assertIsDisplayed()
        compose.onNodeWithContentDescription("a cat").assertIsDisplayed()

        description = "a dog"
        compose.onNodeWithContentDescription("a dog").assertIsDisplayed()
    }

    @Test
    fun `long press calls onLongClick and exposes its label`() {
        var longClicks = 0
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = "a cat",
                    isSensitive = false,
                    onClick = {},
                    modifier = Modifier.size(96.dp),
                    onLongClick = { longClicks++ },
                    onLongClickLabel = "media options",
                )
            }
        }
        val action =
            compose
                .onNode(hasClickAction())
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsActions.OnLongClick)
        assertEquals("media options", action?.label)
        compose.onNode(hasClickAction()).performTouchInput { longClick() }
        assertEquals(1, longClicks)
    }

    @Test
    fun `long press on a covered thumbnail does nothing until it is revealed`() {
        var longClicks = 0
        compose.setContent {
            WiredTheme {
                MediaThumbnail(
                    previewUrl = null,
                    description = "a cat",
                    isSensitive = true,
                    onClick = {},
                    modifier = Modifier.size(96.dp),
                    onLongClick = { longClicks++ },
                )
            }
        }
        assertNull(
            compose
                .onNode(hasClickAction())
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsActions.OnLongClick),
        )
        compose.onNode(hasClickAction()).performTouchInput { longClick() }
        assertEquals(0, longClicks)

        compose.onNode(hasClickAction()).performClick()
        compose.onNode(hasClickAction()).performTouchInput { longClick() }
        assertEquals(1, longClicks)
    }
}
