package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeSendScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private var sends = 0
    private var dismissals = 0

    private val actions =
        ComposeActions(
            fields = ComposeFields(text = TextFieldState(), spoiler = TextFieldState()),
            onToggleSpoiler = {},
            onToggleMarkdown = {},
            onSelectVisibility = {},
            onSelectLanguage = {},
            onToggleRecipient = {},
            onSend = { sends++ },
            onDismissSendFailure = { dismissals++ },
            onClose = {},
            media = ComposeTestDoubles.mediaActions(),
            poll = ComposeTestDoubles.pollActions(),
            schedule = ScheduleActions(onPick = {}, onClear = {}),
            reply = ComposeTestDoubles.replyActions(),
        )

    private fun show(state: ComposeUiState) {
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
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
    fun `shows a send failure with retry and dismiss`() {
        show(ComposeUiState(text = "hi", sendFailure = SessionError.NotFound))
        compose.onNodeWithText("couldn’t send: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(1, sends)
        assertEquals(1, dismissals)
        compose.onRoot().captureRoboImage()
    }

    private fun assertSendFailureReads(
        error: SessionError,
        reason: String,
    ) {
        show(ComposeUiState(text = "hi", sendFailure = error))
        compose.onNodeWithText("couldn’t send: $reason").assertIsDisplayed()
    }

    @Test
    fun `shows the server's reason for a refused send, trimmed`() {
        assertSendFailureReads(
            error = SessionError.Server(422, "  The status is over the character limit\n"),
            reason = "The status is over the character limit",
        )
    }

    @Test
    fun `keeps the short word for a server fault`() {
        assertSendFailureReads(error = SessionError.Server(500, "Internal Server Error"), reason = "server")
    }

    @Test
    fun `keeps the short word for a refusal with a blank reason`() {
        assertSendFailureReads(error = SessionError.Server(422, "  "), reason = "server")
    }

    @Test
    fun `keeps the short word for an unreadable success answer`() {
        assertSendFailureReads(error = SessionError.Server(200, "unreadable answer"), reason = "server")
    }

    @Test
    fun `keeps the short word for a network failure`() {
        assertSendFailureReads(error = SessionError.Network("x"), reason = "network")
    }

    @Test
    fun `shows the hourglass while sending`() {
        show(ComposeUiState(text = "hi", isSending = true))
        compose.onNodeWithContentDescription("sending…").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }
}
