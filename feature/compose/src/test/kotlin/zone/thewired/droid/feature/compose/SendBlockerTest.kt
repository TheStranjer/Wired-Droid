package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SendBlockerTest {
    private fun attachment(status: AttachmentStatus) =
        AttachmentState(
            localId = "media-1",
            uri = "content://media/1",
            mimeType = "image/png",
            description = "",
            status = status,
        )

    private fun written(vararg statuses: AttachmentStatus) =
        ComposeUiState(text = "look", attachments = statuses.map { attachment(it) })

    @Test
    fun `an empty draft is blocked as empty`() {
        assertEquals(SendBlocker.Empty, ComposeUiState().sendBlocker())
    }

    @Test
    fun `text over the limit is too long`() {
        val state = ComposeUiState(text = "look", maxCharacters = 3)
        assertEquals(SendBlocker.TooLong, state.sendBlocker())
    }

    @Test
    fun `a post being answered or quoted that loads blocks the send`() {
        assertEquals(SendBlocker.Loading, ComposeUiState(text = "look", isLoadingReply = true).sendBlocker())
        assertEquals(SendBlocker.Loading, ComposeUiState(text = "look", isLoadingQuote = true).sendBlocker())
    }

    @Test
    fun `an edited post that loads blocks the send`() {
        assertEquals(SendBlocker.LoadingEdit, ComposeUiState(text = "look", isLoadingEdit = true).sendBlocker())
    }

    @Test
    fun `an edited post that could not be loaded blocks the send`() {
        assertEquals(SendBlocker.EditFailed, ComposeUiState(text = "look", isEditFailed = true).sendBlocker())
    }

    @Test
    fun `a reply target that could not be loaded blocks the send`() {
        val state = ComposeUiState(text = "look", replyFailure = SessionError.NotFound)
        assertEquals(SendBlocker.ReplyFailed, state.sendBlocker())
    }

    @Test
    fun `a failed file blocks the send`() {
        val state = written(AttachmentStatus.Failed(SessionError.NotFound))
        assertEquals(SendBlocker.FailedFile, state.sendBlocker())
    }

    @Test
    fun `an uploading file blocks the send`() {
        assertEquals(SendBlocker.Uploading, written(AttachmentStatus.Uploading).sendBlocker())
    }

    @Test
    fun `a poll with an empty option blocks the send`() {
        val state = ComposeUiState(text = "vote", poll = PollEditorState(options = listOf("yes", "")))
        assertEquals(SendBlocker.IncompletePoll, state.sendBlocker())
    }

    @Test
    fun `uploaded and processing files block nothing`() {
        val state = written(AttachmentStatus.Uploaded("srv-1"), AttachmentStatus.Processing("srv-2"))
        assertNull(state.sendBlocker())
    }

    @Test
    fun `every blocker but an empty draft and a failed reply has words`() {
        val silent = setOf(SendBlocker.Empty, SendBlocker.ReplyFailed)
        SendBlocker.entries.forEach { blocker ->
            if (blocker in silent) assertNull(blocker.reason()) else assertNotNull(blocker.reason(), blocker.name)
        }
    }

    @Test
    fun `a draft being sent cannot be sent again`() {
        val state = ComposeUiState(text = "look", isSending = true)
        assertNull(state.sendBlocker())
        assertFalse(state.canSend())
    }
}
