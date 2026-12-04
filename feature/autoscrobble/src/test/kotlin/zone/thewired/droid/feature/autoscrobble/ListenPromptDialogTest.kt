package zone.thewired.droid.feature.autoscrobble

import androidx.activity.ComponentDialog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What the pop-up draws and reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// No wider than 320dp: above that, Robolectric lays a dialog that holds a text field out forever and Compose
// never goes idle (robolectric/robolectric#8460).
@Config(qualifiers = "w320dp-h900dp")
class ListenPromptDialogTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val state =
        ListenPromptUiState(
            id = "1",
            title = "Duvet",
            artist = "bôa",
            album = "",
            accounts = listOf("@erin@pleroma.test", "@wanda@wired1.test"),
        )
    private val reports = mutableListOf<String>()

    /** What the pop-up shows; edits change it, as the view model would. */
    private var current by mutableStateOf(state)

    private fun report(
        line: String,
        edited: ListenPromptUiState = current,
    ) {
        reports += line
        current = edited
    }

    private fun show(
        shown: ListenPromptUiState = state,
        theme: ThemeName = ThemeName.Wired,
    ) {
        val actions =
            ListenPromptActions(
                onTitleChange = { report("title $it", current.copy(title = it)) },
                onArtistChange = { report("artist $it", current.copy(artist = it)) },
                onAlbumChange = { report("album $it", current.copy(album = it)) },
                onPost = { report("post") },
                onSkip = { report("skip") },
            )
        current = shown
        compose.setContent {
            WiredTheme(theme) { ListenPromptDialog(state = current, actions = actions) }
        }
    }

    private fun capture(theme: ThemeName) {
        show(theme = theme)
        compose.onNode(isDialog()).captureRoboImage()
    }

    @Test
    fun `draws the prompt in the wired theme`() = capture(ThemeName.Wired)

    @Test
    fun `draws the prompt in the lain theme`() = capture(ThemeName.Lain)

    @Test
    fun `draws the prompt in the bnet theme`() = capture(ThemeName.Bnet)

    @Test
    fun `shows the fields and the accounts`() {
        show()

        listOf(
            "> check this listen",
            "Duvet",
            "bôa",
            "posts to @erin@pleroma.test, @wanda@wired1.test",
        ).forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `reports edits, post and skip`() {
        show()

        compose.onNodeWithText("Duvet").performTextReplacement("x")
        compose.onNodeWithText("bôa").performTextReplacement("y")
        compose.onNodeWithText("album").performTextReplacement("z")
        compose.onNodeWithText("[post]").performClick()
        compose.onNodeWithText("[skip]").performClick()

        assertEquals(listOf("title x", "artist y", "album z", "post", "skip"), reports)
    }

    @Test
    fun `stays up when the reader goes back`() {
        show()

        compose.runOnUiThread {
            assertIs<ComponentDialog>(ShadowDialog.getLatestDialog()).onBackPressedDispatcher.onBackPressed()
        }

        compose.onNodeWithText("> check this listen").assertIsDisplayed()
        assertTrue(reports.isEmpty())
    }

    @Test
    fun `cannot post without a title`() {
        show(shown = state.copy(title = " "))

        compose.onNodeWithText("[post]").assertIsNotEnabled()
    }
}
