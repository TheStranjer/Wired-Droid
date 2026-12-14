package zone.thewired.droid.feature.admin.connected

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.ConnectedStatus
import kotlin.test.Test

/** Draws the Connected status screen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1800dp")
class ConnectedStatusScreenshotTest {
    /** The Compose rule, which reports what was on screen when a test fails. */
    @get:Rule
    val compose = WiredComposeRule()

    /** The theme being drawn. */
    private var theme by mutableStateOf(ThemeName.Wired)

    /** Shows [status] in the current theme, with a change button when [onChangeSettings] is given. */
    private fun show(
        status: ConnectedStatus?,
        onChangeSettings: (() -> Unit)? = null,
    ) {
        val state = ConnectedStatusUiState(status = status, isLoading = false)
        compose.setContent {
            WiredTheme(theme) {
                ConnectedStatusScreen(
                    account = "@lain@wired.example",
                    state = state,
                    onBack = {},
                    onRefresh = {},
                    onChangeSettings = onChangeSettings,
                )
            }
        }
    }

    @Test
    fun `draws a full report in every theme`() {
        show(ConnectedStatusFixtures.full, onChangeSettings = {})
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/Connected_Full_${next.name}.png")
        }
    }

    @Test
    fun `draws an early report`() {
        show(ConnectedStatusFixtures.early)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Connected_Early.png")
    }

    @Test
    fun `draws the empty state`() {
        show(null)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/Connected_Empty.png")
    }
}
