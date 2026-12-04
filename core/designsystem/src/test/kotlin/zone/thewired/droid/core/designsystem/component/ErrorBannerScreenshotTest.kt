package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A failure short enough to fit beside the buttons. */
private const val MESSAGE = "couldn’t load: network"

/** A failure long enough that it has to wrap. */
private const val LONG_MESSAGE =
    "couldn’t send your post: the server took too long to answer, so check your connection and then try " +
        "sending it again"

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ErrorBannerScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws every variant in every theme`() {
        compose.setContent {
            EveryTheme {
                Column {
                    ErrorBanner(message = MESSAGE)
                    ErrorBanner(message = MESSAGE, onRetry = {})
                    ErrorBanner(message = MESSAGE, onRetry = {}, onDismiss = {})
                    ErrorBanner(message = LONG_MESSAGE, onRetry = {}, onDismiss = {})
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `shows only the buttons it has callbacks for`() {
        compose.setContent { WiredTheme { ErrorBanner(message = MESSAGE) } }
        compose.onNodeWithText(MESSAGE).assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").assertDoesNotExist()
        compose.onNodeWithContentDescription("dismiss").assertDoesNotExist()
    }

    @Test
    fun `uses the retry label it is given`() {
        compose.setContent { WiredTheme { ErrorBanner(message = "x", onRetry = {}, retryLabel = "sign in again") } }
        compose.onNodeWithContentDescription("sign in again").assertExists()
        compose.onNodeWithContentDescription("retry").assertDoesNotExist()
    }

    @Test
    fun `calls onRetry and onDismiss`() {
        var retries = 0
        var dismissals = 0
        compose.setContent {
            WiredTheme { ErrorBanner(message = MESSAGE, onRetry = { retries++ }, onDismiss = { dismissals++ }) }
        }
        compose.onNodeWithContentDescription("retry").performClick()
        assertEquals(1, retries)
        assertEquals(0, dismissals)

        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(1, retries)
        assertEquals(1, dismissals)
    }

    @Test
    fun `announces the message politely`() {
        compose.setContent { WiredTheme { ErrorBanner(message = MESSAGE) } }
        compose
            .onNodeWithText(MESSAGE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }
}
