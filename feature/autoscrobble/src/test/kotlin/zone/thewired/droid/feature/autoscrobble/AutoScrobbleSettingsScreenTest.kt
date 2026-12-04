package zone.thewired.droid.feature.autoscrobble

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the auto-scrobble settings screen draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class AutoScrobbleSettingsScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val reports = mutableListOf<String>()

    /** What the screen shows. */
    private var current by mutableStateOf(AutoScrobbleSettingsUiState())

    private fun show(
        state: AutoScrobbleSettingsUiState = AutoScrobbleSettingsUiState(),
        theme: ThemeName = ThemeName.Wired,
    ) {
        val actions =
            AutoScrobbleSettingsActions(
                onSetEnabled = { reports += "enabled $it" },
                onOpenAccess = { reports += "access" },
                onOpenAppInfo = { reports += "app info" },
                onSetBypassed = { reports += "bypassed $it" },
                onSelectVisibility = { reports += "visibility $it" },
            )
        current = state
        compose.setContent {
            WiredTheme(theme) { AutoScrobbleSettingsScreen(state = current, actions = actions) }
        }
    }

    private fun capture(theme: ThemeName) {
        show(theme = theme)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `draws the settings in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the settings in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the settings in the bnet theme`() = capture(ThemeName.Bnet)

    @Test
    fun `shows the access steps only without access`() {
        show()
        val steps =
            listOf(
                "Wired Droid reads what your music apps play through notification access. " +
                    "it reads media sessions only, never your notifications.",
                "[open notification access]",
                "if the switch there is greyed out as a restricted setting, open app info, tap ⋮, " +
                    "choose allow restricted settings, then try again.",
                "[open app info]",
            )
        steps.forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onNodeWithText("notification access is on").assertDoesNotExist()

        current = AutoScrobbleSettingsUiState(hasAccess = true)

        compose.onNodeWithText("notification access is on").performScrollTo().assertIsDisplayed()
        steps.forEach { compose.onNodeWithText(it).assertDoesNotExist() }
    }

    @Test
    fun `shows the stored choices`() {
        show(
            AutoScrobbleSettingsUiState(
                isEnabled = true,
                isPriorityBypassed = false,
                visibility = Visibility.FollowersOnly,
            ),
        )

        compose.onNodeWithText("auto-scrobble").assertIsOn()
        compose.onNodeWithText("ask me which one counts").assertIsOff()
        compose.onNodeWithText("followers only").assertIsSelected()
        compose.onNodeWithText("public").assertIsNotSelected()
        compose.onNodeWithText("mentioned people only").assertIsNotSelected()
    }

    @Test
    fun `reports each control`() {
        show()

        compose.onNodeWithText("public").assertIsSelected()
        listOf(
            "auto-scrobble",
            "[open notification access]",
            "[open app info]",
            "ask me which one counts",
            "unlisted",
        ).forEach { compose.onNodeWithText(it).performScrollTo().performClick() }

        assertEquals(
            listOf("enabled true", "access", "app info", "bypassed true", "visibility Unlisted"),
            reports,
        )
    }
}
