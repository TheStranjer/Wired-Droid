package zone.thewired.droid.feature.settings.connected

import androidx.compose.ui.test.isDialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** How the language picker looks. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConnectedLanguagesDialogScreenshotTest {
    /** The Compose test rule. */
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws the language picker`() {
        compose.setContent {
            WiredTheme {
                ConnectedLanguagesDialog(
                    kept = LanguageCodes(listOf("en", "ja")),
                    deviceLanguages = LanguageCodes(listOf("de")),
                    onSave = {},
                    onDismiss = {},
                )
            }
        }
        compose.onNode(isDialog()).captureRoboImage()
    }
}
