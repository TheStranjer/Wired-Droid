package zone.thewired.droid.feature.timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.isDialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** How the Connected consent question looks. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h900dp")
class ConnectedConsentDialogScreenshotTest {
    /** The Compose test rule. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    @Test
    fun `draws the consent question in every theme`() {
        compose.setContent {
            WiredTheme(theme) { ConnectedConsentDialog(onChoose = {}, onPostpone = {}) }
        }
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            val image = "build/outputs/roborazzi/ConnectedConsentDialog_${next.name}.png"
            compose.onNode(isDialog()).captureRoboImage(image)
        }
    }
}
