package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** The app's text size in these pictures, as a multiplier of the system's. */
private const val APP_SCALE = 1.5f

/** Draws [content] with its text [APP_SCALE] times the surrounding size. */
@Composable
internal fun AppScaled(content: @Composable () -> Unit) {
    val outer = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density = outer.density, fontScale = outer.fontScale * APP_SCALE),
        content = content,
    )
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class WindowWrappersScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws an alert dialog at the app's text size`() {
        compose.setContent {
            WiredTheme {
                AppScaled {
                    WiredAlertDialog(
                        onDismissRequest = {},
                        confirmButton = { BracketButton(label = "sign out", onClick = {}) },
                        dismissButton = { BracketButton(label = "cancel", onClick = {}) },
                        title = { PromptHeader(title = "sign out?") },
                        text = {
                            Text(
                                text = "Sign out of @lain@wired.example on this device?",
                                color = WiredTheme.colors.foreground,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                    )
                }
            }
        }

        compose.onNodeWithText("> sign out?").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/WiredAlertDialog_scaled.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws a dropdown menu at the app's text size`() {
        compose.setContent {
            WiredTheme {
                AppScaled {
                    Box {
                        WiredDropdownMenu(
                            isExpanded = true,
                            onDismissRequest = {},
                            containerColor = WiredTheme.colors.barBackground,
                        ) {
                            DropdownMenuItem(text = { Text("copy link") }, onClick = {})
                            DropdownMenuItem(text = { Text("share") }, onClick = {})
                        }
                    }
                }
            }
        }

        compose.onNodeWithText("copy link").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/WiredDropdownMenu_scaled.png")
    }
}
