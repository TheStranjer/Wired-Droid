package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.datastore.StoredDraftMedia
import zone.thewired.droid.core.datastore.StoredDraftPoll
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** How the composer's state maps to a stored draft and back. */
class ComposeDraftStorageTest {
    private val savedAt = Instant.fromEpochMilliseconds(5_000)
    private val lain = Handle("lain", "wired.example")
    private val alice = Handle("alice", "a.example")

    private fun file(
        localId: String,
        status: AttachmentStatus,
        description: String = "",
        sentDescription: String = "",
    ) = AttachmentState(
        localId = localId,
        uri = "content://m/$localId",
        mimeType = "image/png",
        description = description,
        status = status,
        sentDescription = sentDescription,
    )

    private fun stored(
        visibility: Visibility = Visibility.Unlisted,
        isMarkdown: Boolean = false,
        poll: StoredDraftPoll? = null,
        scheduledAt: Instant? = null,
        language: String? = null,
    ) = StoredDraft(
        context = "new",
        text = "kept",
        spoilerText = "cw",
        isSpoilerShown = true,
        visibility = visibility,
        isSensitive = true,
        isMarkdown = isMarkdown,
        media = emptyList(),
        poll = poll,
        addressed = emptyList(),
        idempotencyKey = "key",
        scheduledAt = scheduledAt,
        language = language,
        savedAt = savedAt,
    )

    @Test
    fun `names the context of a reply, a quote and a new post`() {
        assertEquals("reply:7", draftContext("7", null))
        assertEquals("quote:q1", draftContext(null, "q1"))
        assertEquals("new", draftContext(null, null))
    }

    @Test
    fun `reads the target back from a context`() {
        assertEquals(DraftTarget(null, null), "new".toDraftTarget())
        assertEquals(DraftTarget("7", null), "reply:7".toDraftTarget())
        assertEquals(DraftTarget(null, "q1"), "quote:q1".toDraftTarget())
        assertEquals(DraftTarget(null, null), "other".toDraftTarget())
    }

    @Test
    fun `a context round-trips to its target`() {
        listOf(DraftTarget("7", null), DraftTarget(null, "q1"), DraftTarget(null, null)).forEach { target ->
            assertEquals(target, draftContext(target.replyToId, target.quoteId).toDraftTarget())
        }
    }

    @Test
    fun `text equal to the prefill but for spaces is not worth keeping`() {
        assertFalse(ComposeUiState().isWorthKeeping(""))
        assertFalse(ComposeUiState(text = " @lain@wired.example").isWorthKeeping("@lain@wired.example "))
        assertTrue(ComposeUiState(text = "@lain@wired.example hi").isWorthKeeping("@lain@wired.example "))
    }

    @Test
    fun `a warning, a file or a poll is worth keeping`() {
        assertTrue(ComposeUiState(spoilerText = "food").isWorthKeeping(""))
        assertTrue(ComposeUiState(attachments = listOf(file("a", AttachmentStatus.Uploading))).isWorthKeeping(""))
        assertTrue(ComposeUiState(poll = PollEditorState()).isWorthKeeping(""))
    }

    @Test
    fun `maps every field of a full draft`() {
        val state =
            ComposeUiState(
                text = "hello",
                spoilerText = "food",
                isSpoilerShown = true,
                visibility = Visibility.Direct,
                isSensitive = true,
                isMarkdown = false,
                attachments =
                    listOf(
                        file("a", AttachmentStatus.Uploading, description = "a cat"),
                        file(
                            localId = "b",
                            status = AttachmentStatus.Uploaded("srv-b"),
                            description = "new",
                            sentDescription = "old",
                        ),
                    ),
                poll = PollEditorState(options = listOf("yes", "no"), durationSeconds = 600, isMultipleChoice = true),
                addressed = listOf(lain, alice),
                scheduledAt = Instant.fromEpochMilliseconds(9_000),
                language = "de",
            )
        val expected =
            StoredDraft(
                context = "reply:7",
                text = "hello",
                spoilerText = "food",
                isSpoilerShown = true,
                visibility = Visibility.Direct,
                isSensitive = true,
                isMarkdown = false,
                media =
                    listOf(
                        StoredDraftMedia(
                            uri = "content://m/a",
                            mimeType = "image/png",
                            description = "a cat",
                            mediaId = null,
                            sentDescription = "",
                        ),
                        StoredDraftMedia(
                            uri = "content://m/b",
                            mimeType = "image/png",
                            description = "new",
                            mediaId = "srv-b",
                            sentDescription = "old",
                        ),
                    ),
                poll = StoredDraftPoll(listOf("yes", "no"), 600, isMultipleChoice = true),
                addressed = listOf("@lain@wired.example", "@alice@a.example"),
                idempotencyKey = "key",
                scheduledAt = Instant.fromEpochMilliseconds(9_000),
                language = "de",
                savedAt = savedAt,
            )
        assertEquals(expected, state.toStoredDraft("reply:7", "key", savedAt))
    }

    @Test
    fun `restoring puts back the choices and the poll`() {
        val poll = StoredDraftPoll(listOf("yes", "no"), 600, isMultipleChoice = true)
        val kept = stored(poll = poll, scheduledAt = Instant.fromEpochMilliseconds(9_000), language = "fr")
        val restored = ComposeUiState(isMarkdownAvailable = true).restoring(kept)
        assertEquals("fr", restored.language)
        assertEquals(Instant.fromEpochMilliseconds(9_000), restored.scheduledAt)
        assertEquals(Visibility.Unlisted, restored.visibility)
        assertTrue(restored.isSpoilerShown)
        assertTrue(restored.isSensitive)
        assertFalse(restored.isMarkdown)
        assertEquals(PollEditorState(listOf("yes", "no"), 600, isMultipleChoice = true), restored.poll)
        assertEquals("", restored.text)
    }

    @Test
    fun `restoring keeps what the server does not offer as it was`() {
        val restored = ComposeUiState().restoring(stored(visibility = Visibility.LocalOnly))
        assertEquals(Visibility.Public, restored.visibility)
        assertTrue(restored.isMarkdown)
        assertNull(restored.poll)
    }

    @Test
    fun `readdresses only those still among the recipients, in their order`() {
        val state = ComposeUiState(replyRecipients = listOf(lain, alice), addressed = listOf(lain, alice))
        val readdressed = state.readdressing(listOf("@gone@x.example", "@alice@a.example"))
        assertEquals(listOf(alice), readdressed.addressed)
    }
}
