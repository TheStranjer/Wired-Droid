package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the composer shows when the post being answered could not be loaded. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeReplyFailureScreenTest {
    @get:Rule
    val compose = WiredComposeRule()

    private val calls = mutableListOf<String>()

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
            reply = ComposeTestDoubles.replyActions(calls),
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
    fun `shows the reply failure with retry and continue`() {
        show(ComposeUiState(isReply = true, replyFailure = SessionError.NotFound))
        compose.onNodeWithText("> reply").assertIsDisplayed()
        compose.onNodeWithText("couldn’t load the post you’re replying to: not found").assertIsDisplayed()
        compose.onNodeWithContentDescription("retry").performClick()
        compose.onNodeWithContentDescription("continue").performClick()
        assertEquals(listOf("retry", "continue"), calls)
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `never says new post for a reply`() {
        show(ComposeUiState(isReply = true))
        compose.onNodeWithText("> reply").assertIsDisplayed()
        compose.onNodeWithText("> new post").assertDoesNotExist()
    }

    @Test
    fun `warns while the reply is unchecked`() {
        show(
            ComposeUiState(
                text = "hi",
                visibility = Visibility.FollowersOnly,
                isReply = true,
                isReplyUnchecked = true,
            ),
        )
        compose.onNodeWithText("the visibility of the post you’re replying to could not be checked").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsEnabled()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun `asks who may see an unchecked reply`() {
        show(
            ComposeUiState(
                visibility = Visibility.FollowersOnly,
                isReply = true,
                isReplyUnchecked = true,
                isReplyVisibilityAsked = true,
            ),
        )
        compose.onNodeWithText("> who sees this reply?").assertIsDisplayed()
        compose.onNodeWithContentDescription("keep followers only").performClick()
        compose.onNodeWithContentDescription("make it public").performClick()
        compose.onNodeWithContentDescription("retry").performClick()
        compose.onNodeWithContentDescription("discard draft").performClick()
        assertEquals(listOf("keep", "public", "retry", "discard"), calls)
        captureScreenRoboImage()
    }
}
