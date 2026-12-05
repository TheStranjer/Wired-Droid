package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import zone.thewired.droid.feature.compose.ComposeTestDoubles.target
import kotlin.test.Test

/** The composer screen while it edits a published post. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeEditScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val actions =
        ComposeActions(
            fields = ComposeFields(text = TextFieldState(), spoiler = TextFieldState()),
            onToggleSpoiler = {},
            onToggleMarkdown = {},
            onSelectVisibility = {},
            onSelectLanguage = {},
            onToggleRecipient = {},
            onSend = {},
            onDismissSendFailure = {},
            onClose = {},
            media = ComposeTestDoubles.mediaActions(),
            poll = ComposeTestDoubles.pollActions(),
            schedule = ScheduleActions(onPick = {}, onClear = {}),
            reply = ComposeTestDoubles.replyActions(),
        )

    /** The state the screen shows; a test may replace it while the screen is up. */
    private var shown by mutableStateOf(ComposeUiState())

    /** The theme the screen is drawn in; a test may replace it while the screen is up. */
    private var theme by mutableStateOf(ThemeName.Wired)

    private fun show(state: ComposeUiState) {
        shown = state
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(theme) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ComposeScreen(state = shown, now = now, actions = actions, snackbar = snackbar)
                }
            }
        }
    }

    @Test
    fun `the edit heading`() {
        show(
            ComposeUiState(
                text = "Hello world",
                editing = target(),
                visibility = Visibility.Unlisted,
                availableVisibilities = listOf(Visibility.Unlisted),
                attachments =
                    listOf(
                        AttachmentState(
                            localId = "attached:m1",
                            uri = "",
                            mimeType = "image/*",
                            description = "a cat",
                            status = AttachmentStatus.Uploaded("m1"),
                            sentDescription = "a cat",
                        ),
                    ),
            ),
        )
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        compose.onNodeWithContentDescription("poll").assertIsNotEnabled()
        ThemeName.entries.forEach { next ->
            theme = next
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/outputs/roborazzi/ComposeScreen_edit_${next.name}.png")
        }
    }

    @Test
    fun `says edit while the edited post loads or after it failed`() {
        show(ComposeUiState(isLoadingEdit = true))
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        shown = ComposeUiState(text = "x", isEditFailed = true)
        compose.waitForIdle()
        compose.onNodeWithText("> edit post").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
    }
}
