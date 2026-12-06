package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import kotlin.test.Test
import kotlin.test.assertEquals

/** The language button and the menu it opens. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeLanguageScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val picked = mutableListOf<String?>()

    private val actions =
        ComposeActions(
            fields = ComposeFields(text = TextFieldState(), spoiler = TextFieldState()),
            onToggleSpoiler = {},
            onToggleMarkdown = {},
            onSelectVisibility = {},
            onSelectLanguage = { picked += it },
            onToggleRecipient = {},
            onSend = {},
            onDismissSendFailure = {},
            onClose = {},
            media = ComposeTestDoubles.mediaActions(),
            poll = ComposeTestDoubles.pollActions(),
            schedule = ScheduleActions(onPick = {}, onClear = {}),
            reply = ComposeTestDoubles.replyActions(),
        )

    private fun show(state: ComposeUiState) {
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ComposeScreen(state = state, now = now, actions = actions, snackbar = snackbar)
                }
            }
        }
    }

    @Test
    fun `shows automatic until a language is chosen`() {
        show(ComposeUiState())
        compose.onNodeWithText("auto").assertDoesNotExist()
        compose.onNodeWithContentDescription("language: automatic").assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun `shows the chosen language`() {
        show(ComposeUiState(language = "de"))
        compose.onNodeWithContentDescription("language: Deutsch").assertIsDisplayed().assertIsSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `offers the account's language first and picks one`() {
        show(ComposeUiState(defaultLanguage = "de"))
        compose.onNodeWithContentDescription("language: automatic").performClick()
        compose.onNodeWithText("automatic").assertIsDisplayed()
        compose.onNodeWithText("English (en)").assertIsDisplayed()
        compose.onNodeWithText("Deutsch (de)").assertIsDisplayed()
        compose.onNodeWithText("Deutsch (de)").performClick()
        compose.onNodeWithText("Deutsch (de)").assertDoesNotExist()
        compose.onNodeWithContentDescription("language: automatic").performClick()
        compose.onNodeWithText("automatic").performClick()
        assertEquals(listOf("de", null), picked)
    }

    @Test
    fun `an edit offers no language`() {
        show(ComposeUiState(isLoadingEdit = true))
        compose.onNodeWithContentDescription("language: automatic").assertDoesNotExist()
    }

    @Test
    fun `draws every tool on one row at 360dp`() {
        val state = ComposeUiState(isMarkdownAvailable = true, isPollAvailable = true)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.width(360.dp).background(WiredTheme.colors.background)) {
                    ComposeScreen(state = state, now = now, actions = actions, snackbar = snackbar)
                }
            }
        }
        compose.onNodeWithContentDescription("cw").assertIsDisplayed()
        compose.onNodeWithContentDescription("emoji").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }
}
