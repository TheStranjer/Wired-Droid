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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import zone.thewired.droid.core.composetesting.WiredComposeRule
import zone.thewired.droid.core.designsystem.theme.ThemeName
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.feature.compose.ComposeTestDoubles.now
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp")
class ComposeEditorsScreenTest {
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
            media = ComposeTestDoubles.mediaActions(calls),
            poll = ComposeTestDoubles.pollActions(calls),
            schedule = ScheduleActions(onPick = {}, onClear = {}),
            reply = ComposeTestDoubles.replyActions(),
        )

    private val twoAttachments =
        ComposeUiState(
            text = "look",
            attachments =
                listOf(
                    attachment(1, AttachmentStatus.Uploading, description = "a cat"),
                    AttachmentState(
                        localId = "media-2",
                        uri = "content://media/2",
                        mimeType = "image/png",
                        description = "",
                        status = AttachmentStatus.Failed(SessionError.NotFound),
                    ),
                ),
        )

    private fun show(state: ComposeUiState) {
        actions.fields.text.setTextAndPlaceCursorAtEnd(state.text)
        actions.fields.spoiler.setTextAndPlaceCursorAtEnd(state.spoilerText)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                Box(Modifier.background(WiredTheme.colors.background)) {
                    ComposeScreen(state = state, now = now, actions = actions, snackbar = snackbar)
                }
            }
        }
    }

    private fun attachment(
        number: Int,
        status: AttachmentStatus,
        description: String = "",
    ) = AttachmentState(
        localId = "media-$number",
        uri = "content://media/$number",
        mimeType = "image/png",
        description = description,
        status = status,
    )

    @Test
    fun `shows an uploading and a failed attachment`() {
        show(twoAttachments)
        compose.onAllNodesWithText("describe it for people who can’t see it").assertCountEquals(2)
        compose.onNodeWithText("a cat").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("remove").assertCountEquals(2)
        compose.onNodeWithContentDescription("retry").assertIsDisplayed()
        compose.onNodeWithText("upload failed").assertIsDisplayed()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
        compose.onNodeWithContentDescription("sensitive").assertIsNotSelected()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `passes the attachment buttons and descriptions on`() {
        show(twoAttachments)
        compose.onNodeWithContentDescription("retry").performClick()
        compose.onAllNodesWithContentDescription("remove")[0].performClick()
        compose.onNodeWithContentDescription("sensitive").performClick()
        compose.onNodeWithContentDescription("media").performClick()
        compose.onAllNodes(hasSetTextAction())[2].performTextInput("dog")
        assertEquals(listOf("retry media-2", "remove media-1", "sensitive", "add", "describe media-2 dog"), calls)
    }

    @Test
    fun `shows a file the server processes`() {
        val processing =
            attachment(1, AttachmentStatus.Processing("srv-1"), description = "a cat").copy(sentDescription = "a cat")
        show(ComposeUiState(attachments = listOf(processing)))
        compose.onNodeWithText("processing…").assertIsDisplayed()
        compose.onNodeWithText("a cat").assertIsEnabled()
        compose.onNodeWithContentDescription("send").assertIsEnabled()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `keeps the description of an uploaded file editable and says it was sent`() {
        val uploaded =
            attachment(1, AttachmentStatus.Uploaded("srv-1"), description = "a cat").copy(sentDescription = "a cat")
        show(ComposeUiState(attachments = listOf(uploaded), isSensitive = true))
        compose.onNodeWithText("a cat").assertIsEnabled()
        compose.onNodeWithText("description sent").assertIsDisplayed()
        compose.onNodeWithContentDescription("sensitive").assertIsSelected()
        compose.onNodeWithContentDescription("send").assertIsEnabled()
    }

    @Test
    fun `says a changed description goes with the post`() {
        val changed = attachment(1, AttachmentStatus.Uploaded("srv-1"), description = "a cat")
        show(ComposeUiState(attachments = listOf(changed)))
        compose.onNodeWithText("description changes when you send").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `says how many files of the draft expired`() {
        show(ComposeUiState(expiredMediaCount = 2))
        compose.onNodeWithText("2 files of this draft expired on the server and were removed").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
        compose.onNodeWithContentDescription("dismiss").performClick()
        assertEquals(listOf("dismiss expired"), calls)
    }

    @Test
    fun `says that one file of the draft expired`() {
        show(ComposeUiState(expiredMediaCount = 1))
        compose.onNodeWithText("1 file of this draft expired on the server and was removed").assertIsDisplayed()
    }

    @Test
    fun `shows drafts only when they can be opened`() {
        var shown by mutableStateOf(actions)
        compose.setContent {
            val snackbar = remember { SnackbarHostState() }
            WiredTheme(ThemeName.Wired) {
                ComposeScreen(state = ComposeUiState(), now = now, actions = shown, snackbar = snackbar)
            }
        }
        compose.onNodeWithContentDescription("drafts").assertDoesNotExist()
        shown = actions.copy(onOpenDrafts = { calls += "drafts" })
        compose.onNodeWithContentDescription("drafts").performClick()
        assertEquals(listOf("drafts"), calls)
    }

    @Test
    fun `offers the media button until the limit and not beside a poll`() {
        show(ComposeUiState(limits = ServerLimits.DEFAULT.copy(maxMediaAttachments = 1)))
        compose.onNodeWithContentDescription("media").assertIsEnabled()
        compose.onNodeWithContentDescription("poll").assertIsEnabled()
        compose.onNodeWithContentDescription("sensitive").assertDoesNotExist()
    }

    @Test
    fun `disables the media button at the limit and the poll button with media`() {
        val state = ComposeUiState(limits = ServerLimits.DEFAULT.copy(maxMediaAttachments = 1))
        show(state.copy(attachments = listOf(attachment(1, AttachmentStatus.Uploaded("srv-1")))))
        compose.onNodeWithContentDescription("media").assertIsNotEnabled()
        compose.onNodeWithContentDescription("poll").assertIsNotEnabled()
    }

    @Test
    fun `asks for a poll and for the picker from the bottom bar`() {
        show(ComposeUiState())
        compose.onNodeWithContentDescription("poll").performClick()
        assertEquals(listOf("add poll"), calls)
        compose.onNodeWithContentDescription("media").performClick()
        assertEquals(listOf("add poll", "add"), calls)
    }

    @Test
    fun `shows the poll editor`() {
        show(
            ComposeUiState(text = "vote", poll = PollEditorState(options = listOf("yes", ""), durationSeconds = 3_600)),
        )
        compose.onNodeWithText("option 1").assertIsDisplayed()
        compose.onNodeWithText("option 2").assertIsDisplayed()
        compose.onNodeWithText("yes").assertIsDisplayed()
        compose.onNodeWithContentDescription("1 h").assertIsDisplayed()
        compose.onNodeWithContentDescription("multiple choice").assertIsNotSelected()
        compose.onNodeWithContentDescription("remove poll").assertIsDisplayed()
        compose.onNodeWithContentDescription("poll").assertIsNotEnabled()
        compose.onNodeWithContentDescription("media").assertIsNotEnabled()
        compose.onNodeWithContentDescription("send").assertIsNotEnabled()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun `passes the poll buttons and options on`() {
        val poll = PollEditorState(options = listOf("a", "b", "c"), isMultipleChoice = true)
        show(ComposeUiState(text = "vote", poll = poll))
        compose.onNodeWithContentDescription("multiple choice").assertIsSelected().performClick()
        compose.onNodeWithContentDescription("add option").performClick()
        compose.onNodeWithContentDescription("remove poll").performClick()
        compose.onAllNodesWithContentDescription("remove")[1].performClick()
        compose.onAllNodes(hasSetTextAction())[3].performTextInput("d")
        assertEquals(listOf("multiple", "add option", "remove poll", "remove option 1", "option 2 dc"), calls)
    }

    @Test
    fun `offers no way to remove an option below two`() {
        show(ComposeUiState(poll = PollEditorState()))
        compose.onAllNodesWithContentDescription("remove").assertCountEquals(0)
    }

    @Test
    fun `stops offering options at the limit`() {
        val limits = ServerLimits.DEFAULT.copy(maxPollOptions = 2)
        show(ComposeUiState(limits = limits, poll = PollEditorState()))
        compose.onNodeWithContentDescription("add option").assertIsNotEnabled()
    }

    @Test
    fun `picks a duration from the menu of what the server allows`() {
        val limits = ServerLimits.DEFAULT.copy(maxPollExpirationSeconds = 86_400)
        show(ComposeUiState(limits = limits, poll = PollEditorState(durationSeconds = 3_600)))
        compose.onNodeWithContentDescription("1 h").performClick()
        listOf("5 min", "30 min", "1 h", "6 h", "1 d").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("3 d").assertDoesNotExist()
        compose.onNodeWithText("6 h").performClick()
        assertEquals(listOf("duration 21600"), calls)
        compose.onNodeWithText("5 min").assertDoesNotExist()
    }
}
