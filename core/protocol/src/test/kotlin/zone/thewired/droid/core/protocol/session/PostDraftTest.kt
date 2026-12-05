package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class PostDraftTest {
    private val poll = PollDraft(options = listOf("a", "b"), expiresInSeconds = 300, isMultipleChoice = false)

    @Test
    fun `a bare draft is plain text with nothing attached`() {
        val draft = PostDraft(text = "hi", visibility = Visibility.Public)

        assertEquals("", draft.spoilerText)
        assertFalse(draft.isSensitive)
        assertEquals(emptyList(), draft.mediaIds)
        assertNull(draft.poll)
        assertNull(draft.replyToId)
        assertNull(draft.idempotencyKey)
        assertNull(draft.language)
    }

    @Test
    fun `each option left out takes its default while the others are kept`() {
        val full =
            PostDraft(
                text = "hi",
                visibility = Visibility.Direct,
                spoilerText = "cw",
                isSensitive = true,
                mediaIds = listOf("m"),
                poll = poll,
                replyToId = "7",
            )

        assertEquals(
            full.copy(spoilerText = ""),
            PostDraft(
                text = "hi",
                visibility = Visibility.Direct,
                isSensitive = true,
                mediaIds = listOf("m"),
                poll = poll,
                replyToId = "7",
            ),
        )
        assertEquals(
            full.copy(isSensitive = false, mediaIds = emptyList()),
            PostDraft(text = "hi", visibility = Visibility.Direct, spoilerText = "cw", poll = poll, replyToId = "7"),
        )
        assertEquals(
            full.copy(poll = null, replyToId = null),
            PostDraft(
                text = "hi",
                visibility = Visibility.Direct,
                spoilerText = "cw",
                isSensitive = true,
                mediaIds = listOf("m"),
            ),
        )
    }
}
