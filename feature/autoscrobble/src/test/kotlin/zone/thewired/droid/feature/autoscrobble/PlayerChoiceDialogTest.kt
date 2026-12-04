package zone.thewired.droid.feature.autoscrobble

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import kotlin.test.assertEquals

private const val SPOTIFY = "com.spotify.music"
private const val YOUTUBE = "com.google.android.youtube"

/** What the pick between players draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class PlayerChoiceDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val state =
        PlayerChoiceUiState(listOf(PlayerOption(SPOTIFY, "Spotify"), PlayerOption(YOUTUBE, "YouTube")))
    private val reports = mutableListOf<String>()

    private fun show(theme: ThemeName = ThemeName.Wired) {
        compose.setContent {
            WiredTheme(theme) {
                PlayerChoiceDialog(
                    state = state,
                    onChoose = { reports += "choose $it" },
                    onNotNow = { reports += "not now" },
                )
            }
        }
    }

    private fun capture(theme: ThemeName) {
        show(theme)
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `draws the choice in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the choice in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the choice in the bnet theme`() = capture(ThemeName.Bnet)

    @Test
    fun `reports the pick`() {
        show()
        compose.onNodeWithText("> which one counts?").assertIsDisplayed()

        compose.onNodeWithText("[YouTube]").performClick()

        assertEquals(listOf("choose $YOUTUBE"), reports)
    }

    @Test
    fun `reports not now`() {
        show()

        compose.onNodeWithText("[not now]").performClick()

        assertEquals(listOf("not now"), reports)
    }
}
