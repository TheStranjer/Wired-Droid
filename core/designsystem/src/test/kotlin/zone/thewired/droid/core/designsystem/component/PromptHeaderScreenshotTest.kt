package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PromptHeaderScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @Test
    fun `draws the prompt in every theme`() {
        compose.setContent {
            Column {
                ThemeName.entries.forEach { theme ->
                    WiredTheme(theme) {
                        Box(Modifier.background(WiredTheme.colors.background)) {
                            PromptHeader(title = theme.name)
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `is announced as a heading with the prompt as visible text`() {
        compose.setContent { WiredTheme { PromptHeader(title = "timeline") } }
        compose
            .onNodeWithText("> timeline")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }
}
