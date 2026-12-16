package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class PostInteractionTest {
    private val time = Instant.fromEpochSeconds(1_700_000_000)

    private val author =
        Author(
            id = "1",
            handle = Handle("alice", "example.social"),
            displayName = "Alice",
            avatarUrl = null,
            emojis = emptyList(),
            isBot = false,
            isLocked = false,
        )

    private val untouched =
        Post(
            id = "100",
            url = null,
            author = author,
            createdAt = time,
            editedAt = null,
            content = "<p>hi</p>",
            spoilerText = "",
            isSensitive = false,
            visibility = Visibility.Public,
            media = emptyList(),
            poll = null,
            mentions = emptyList(),
            tags = emptyList(),
            emojis = emptyList(),
            replyToId = null,
            repliesCount = 0,
            boostsCount = 0,
            favouritesCount = 0,
            isFavourited = false,
            isBoosted = false,
            isBookmarked = false,
            reactions = emptyList(),
            boost = null,
        )

    private fun poll(hasVoted: Boolean): Poll =
        Poll(
            id = "p1",
            options = listOf(PollOption(title = "yes", votesCount = 1)),
            expiresAt = null,
            isExpired = false,
            isMultipleChoice = false,
            votesCount = 1,
            votersCount = 1,
            ownVotes = emptyList(),
            hasVoted = hasVoted,
        )

    private fun reaction(isMine: Boolean): Reaction = Reaction(emoji = "👍", url = null, count = 1, isMine = isMine)

    @Test
    fun `a post untouched by the reader is not acted on`() {
        assertFalse(untouched.hasViewerInteracted())
    }

    @Test
    fun `a favourite, a boost or a bookmark counts`() {
        assertTrue(untouched.copy(isFavourited = true).hasViewerInteracted())
        assertTrue(untouched.copy(isBoosted = true).hasViewerInteracted())
        assertTrue(untouched.copy(isBookmarked = true).hasViewerInteracted())
    }

    @Test
    fun `the reader's own reaction counts and someone else's does not`() {
        assertTrue(untouched.copy(reactions = listOf(reaction(isMine = true))).hasViewerInteracted())
        assertFalse(untouched.copy(reactions = listOf(reaction(isMine = false))).hasViewerInteracted())
    }

    @Test
    fun `a vote counts and an unvoted poll does not`() {
        assertTrue(untouched.copy(poll = poll(hasVoted = true)).hasViewerInteracted())
        assertFalse(untouched.copy(poll = poll(hasVoted = false)).hasViewerInteracted())
    }
}
