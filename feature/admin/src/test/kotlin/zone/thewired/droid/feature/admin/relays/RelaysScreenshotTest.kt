package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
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
import zone.thewired.droid.core.protocol.admin.AdminRelay
import kotlin.test.Test

/** Draws the relays screen and its unfollow question. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class RelaysScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Actions that do nothing. */
    private val actions =
        RelaysActions(
            onBack = {},
            onRetry = {},
            onFollow = {},
            onUnfollow = { _, _ -> },
            onDismissError = {},
        )

    /** Shows [relays] in the current theme. */
    private fun show(relays: List<AdminRelay>) {
        val state = RelaysUiState(relays = relays, isLoading = false)
        val address = TextFieldState()
        compose.setContent {
            WiredTheme(theme) {
                RelaysScreen(account = "@lain@wired.example", state = state, address = address, actions = actions)
            }
        }
    }

    @Test
    fun `draws the relays in every theme`() {
        show(RelaysFixtures.relays)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Relays_${next.name}.png")
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `draws the forced unfollow question`() {
        show(listOf(RelaysFixtures.accepted))
        compose.onNodeWithText("[unfollow]").performClick()
        compose.onNodeWithText("even if the relay does not answer").performClick().assertIsOn()
        captureScreenRoboImage("build/outputs/roborazzi/Relays_UnfollowDialog.png")
    }
}
