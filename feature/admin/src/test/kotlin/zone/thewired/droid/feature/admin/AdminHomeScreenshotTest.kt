package zone.thewired.droid.feature.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

/** Draws the admin home. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdminHomeScreenshotTest {
    /** Hosts the screen. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme the screen is drawn in; changing it redraws. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /**
     * Shows the screen with a button for each of [sections], or, when [isGrantNeeded], with the offer of the admin
     * sign-in after a start that failed.
     */
    private fun showHome(
        sections: List<AdminSection>,
        isGrantNeeded: Boolean = false,
    ) {
        compose.setContent {
            WiredTheme(theme) {
                AdminHomeScreen(
                    sections = AdminSections(sections),
                    account = "@lain@wired.example",
                    onOpen = {},
                    onBack = {},
                    isGrantNeeded = isGrantNeeded,
                    hasError = isGrantNeeded,
                )
            }
        }
    }

    /** The offer of the admin sign-in and what it says after a failure, in each palette. */
    @Test
    fun `home offering the admin sign-in in every theme`() {
        showHome(sections = AdminSection.entries, isGrantNeeded = true)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/AdminHomeGrant_${next.name}.png")
        }
    }

    /** Every button, in each palette. */
    @Test
    fun `home with every section in every theme`() {
        showHome(AdminSection.entries)
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/AdminHome_${next.name}.png")
        }
    }

    /** The message an account without a section sees. */
    @Test
    fun `home with nothing to administer`() {
        showHome(emptyList())
        compose.onRoot().captureRoboImage()
    }
}
