package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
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

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ScrobbleScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<Visibility>()
    private var lookUps = 0
    private var sends = 0
    private var closes = 0

    private val actions =
        ScrobbleActions(
            fields =
                ScrobbleFields(
                    link = TextFieldState(),
                    title = TextFieldState(),
                    artist = TextFieldState(),
                    album = TextFieldState(),
                    length = TextFieldState(),
                ),
            onLookUp = { lookUps++ },
            onSelectVisibility = { picked += it },
            onSend = { sends++ },
            onClose = { closes++ },
        )

    /** The state the screen shows; a test may replace it while the screen is up. */
    private val shown = mutableStateOf(ScrobbleUiState())

    private fun show(state: ScrobbleUiState = ScrobbleUiState(isSupported = true)) {
        shown.value = state
        actions.fields.title.setTextAndPlaceCursorAtEnd(state.title)
        actions.fields.length.setTextAndPlaceCursorAtEnd(state.lengthText)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ScrobbleScreen(
                        state = shown.value,
                        actions = actions,
                        snackbar = snackbar,
                        accountHandle = "@me@example.social",
                    )
                }
            }
        }
    }

    @Test
    fun `shows the empty form`() {
        show()
        compose.onNodeWithText("> scrobble").assertIsDisplayed()
        listOf("link", "title", "artist", "album", "length (m:ss)").forEach { label ->
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("public").assertIsDisplayed()
        compose.onNodeWithContentDescription("post").assertIsNotEnabled()
        compose.onNodeWithText("this server doesn’t keep listens").assertDoesNotExist()
        compose.onNodeWithText("the artist is a guess; check it").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `looks up the link from the button and the keyboard`() {
        show()
        compose.onNodeWithContentDescription("look up").performClick()
        assertEquals(1, lookUps)
        compose.onNodeWithText("link").performImeAction()
        assertEquals(2, lookUps)
    }

    @Test
    fun `says that it is looking up and waits`() {
        show(ScrobbleUiState(lookup = LookupState.Looking, isSupported = true))
        compose.onNodeWithText("looking up…").assertIsDisplayed()
        compose.onNodeWithContentDescription("look up").assertIsNotEnabled()
    }

    @Test
    fun `says that the link filled the form`() {
        show(ScrobbleUiState(lookup = LookupState.Filled("x", false), isSupported = true))
        compose.onNodeWithText("filled in from the link — check it before posting").assertIsDisplayed()
        compose.onNodeWithText("the artist is a guess; check it").assertDoesNotExist()
    }

    @Test
    fun `says that no lookup knows the link`() {
        show(ScrobbleUiState(lookup = LookupState.Unknown, isSupported = true))
        compose.onNodeWithText("no lookup knows this link; fill the form in yourself").assertIsDisplayed()
    }

    @Test
    fun `says that the link could not be read`() {
        show(ScrobbleUiState(lookup = LookupState.Failed, isSupported = true))
        compose.onNodeWithText("couldn’t read that link; fill the form in yourself").assertIsDisplayed()
    }

    @Test
    fun `asks the reader to check a guessed artist`() {
        actions.fields.link.setTextAndPlaceCursorAtEnd("https://example.com/x")
        actions.fields.artist.setTextAndPlaceCursorAtEnd("bôa")
        actions.fields.album.setTextAndPlaceCursorAtEnd("Twilight")
        show(
            ScrobbleUiState(
                lookup = LookupState.Filled("x", true),
                title = "Duvet",
                lengthText = "3:25",
                isSupported = true,
            ),
        )
        compose.onNodeWithText("the artist is a guess; check it").assertIsDisplayed()
        compose.onNodeWithText("write the length as m:ss, at least 0:10").assertDoesNotExist()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `flags an unreadable length`() {
        show(ScrobbleUiState(lengthText = "3:99", isSupported = true))
        compose.onNodeWithText("write the length as m:ss, at least 0:10").assertIsDisplayed()
    }

    @Test
    fun `posts when the form can be posted`() {
        val ready = ScrobbleUiState(title = "Duvet", isSupported = true)
        show(ready)
        compose.onNodeWithContentDescription("post").assertIsEnabled().performClick()
        assertEquals(1, sends)
        shown.value = ready.copy(isSending = true)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("posting…").assertIsNotEnabled()
    }

    @Test
    fun `says when the server keeps no listens`() {
        show(ScrobbleUiState(title = "Duvet", isSupported = false))
        compose.onNodeWithText("this server doesn’t keep listens").assertIsDisplayed()
        compose.onNodeWithContentDescription("post").assertIsNotEnabled()
    }

    @Test
    fun `picks a visibility`() {
        show()
        compose.onNodeWithContentDescription("public").performClick()
        listOf("unlisted", "followers", "direct").forEach { name ->
            compose.onNodeWithText(name).assertIsDisplayed()
        }
        compose.onNodeWithText("unlisted").performClick()
        assertEquals(listOf(Visibility.Unlisted), picked)
        compose.onNodeWithText("followers").assertDoesNotExist()
    }

    @Test
    fun `names every visibility on its button`() {
        show()
        val names =
            mapOf(
                Visibility.Public to "public",
                Visibility.Unlisted to "unlisted",
                Visibility.FollowersOnly to "followers",
                Visibility.Direct to "direct",
                Visibility.LocalOnly to "public",
            )
        names.forEach { (visibility, name) ->
            shown.value = ScrobbleUiState(visibility = visibility)
            compose.waitForIdle()
            compose.onNodeWithContentDescription(name).assertIsDisplayed()
        }
    }

    @Test
    fun `shows the active account and closes with back`() {
        show()
        compose.onNodeWithText("@me@example.social").assertIsDisplayed()
        compose.onNodeWithContentDescription("back").performClick()
        assertEquals(1, closes)
    }
}
