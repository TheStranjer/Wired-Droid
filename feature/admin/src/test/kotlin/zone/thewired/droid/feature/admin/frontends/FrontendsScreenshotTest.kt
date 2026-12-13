package zone.thewired.droid.feature.admin.frontends

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test

/** Draws the frontends screen and its install question. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class FrontendsScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        FrontendsActions(
            onBack = {},
            onRetry = {},
            onInstall = {},
            onMakeDefault = {},
            onDismiss = {},
        )

    /** Shows two frontends and an install notice in the current theme. */
    private fun show() {
        val state =
            FrontendsUiState(
                frontends = FrontendsFixtures.frontends,
                isLoading = false,
                notice = FrontendNotice.Installed("pleroma-fe"),
            )
        compose.setContent {
            WiredTheme(theme) {
                FrontendsScreen(account = "@lain@wired.example", state = state, actions = actions)
            }
        }
    }

    @Test
    fun `draws the frontends in every theme`() {
        show()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Frontends_${next.name}.png")
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the install question`() {
        show()
        compose.onNodeWithText("[install]").performClick()
        compose.onNodeWithText("> install admin-fe?").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/Frontends_InstallDialog.png")
    }
}
