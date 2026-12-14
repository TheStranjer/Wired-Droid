package zone.thewired.droid.feature.settings.connected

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
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedWeights
import kotlin.test.Test

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ConnectedWeightsScreenshotTest {
    @get:Rule
    val compose = WiredComposeRule()

    /** The screen of a reader whose weights and preferences arrived. */
    private val loaded =
        ConnectedWeightsUiState(
            isLoading = false,
            weights = ConnectedWeights(),
            preferences = ConnectedPreferences(ConnectedConsent.Learning, true, listOf("en", "ja")),
        )

    private fun capture(
        state: ConnectedWeightsUiState,
        theme: ThemeName = ThemeName.Wired,
    ) {
        val actions =
            ConnectedWeightsActions(
                onBack = {},
                onPreview = { _, _ -> },
                onSave = {},
                onReset = {},
                onRetry = {},
                onDismissError = {},
            )
        compose.setContent {
            WiredTheme(theme) {
                ConnectedWeightsScreen(state = state, actions = actions, account = "@lain@wired.example")
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `the weights`() = capture(loaded)

    @Test
    fun `the weights in lain`() = capture(state = loaded, theme = ThemeName.Lain)

    @Test
    fun `a server without the connected timeline`() =
        capture(ConnectedWeightsUiState(isLoading = false, isSupported = false))

    @Test
    fun `draws ranking on the phone with its model shared`() =
        capture(
            loaded.copy(
                preferences = ConnectedPreferences(ConnectedConsent.Device, true, listOf("en")),
                isModelShared = true,
            ),
        )

    @Test
    fun `draws Connected turned off`() =
        capture(loaded.copy(preferences = ConnectedPreferences(ConnectedConsent.Off, false, listOf("en"))))
}
