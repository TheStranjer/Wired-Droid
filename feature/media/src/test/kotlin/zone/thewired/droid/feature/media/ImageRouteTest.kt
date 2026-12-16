package zone.thewired.droid.feature.media

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageRouteTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var closes = 0

    private fun show() {
        compose.setContent {
            WiredTheme(ThemeName.Wired) {
                ImageRoute(
                    url = "https://x.test/a.png",
                    description = "Lain",
                    onClose = { closes++ },
                    accountHandle = "@me@x.test",
                )
            }
        }
    }

    @Test
    fun `shows the image with its description as the only position`() {
        show()
        compose.onNodeWithText("Lain").assertIsDisplayed()
        compose.onNodeWithText("> media 1/1").assertIsDisplayed()
        compose.onNodeWithText("@me@x.test").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `closes through onClose`() {
        show()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun `imageState holds one image at position 0`() {
        val image =
            MediaAttachment(
                id = "https://x.test/a.png",
                type = MediaType.Image,
                url = "https://x.test/a.png",
                previewUrl = null,
                description = "Lain",
                blurhash = null,
                width = null,
                height = null,
            )
        assertEquals(
            MediaUiState.Loaded(media = listOf(image), initialIndex = 0),
            imageState(url = "https://x.test/a.png", description = "Lain"),
        )
    }
}
