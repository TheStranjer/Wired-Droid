package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class PostTest {
    private val time = Instant.fromEpochSeconds(1_700_000_000)

    private val author =
        Author(
            id = "1",
            handle = Handle("alice", "example.social"),
            displayName = "Alice :blob:",
            avatarUrl = null,
            emojis = listOf(CustomEmoji(shortcode = "blob", url = "https://example.social/blob.png")),
            isBot = false,
            isLocked = true,
        )

    private fun post(boost: Boost? = null): Post =
        Post(
            id = "100",
            url = "https://example.social/@alice/100",
            author = author,
            createdAt = time,
            editedAt = null,
            content = "<p>hi</p>",
            spoilerText = "",
            isSensitive = false,
            visibility = Visibility.Public,
            media =
                listOf(
                    MediaAttachment(
                        id = "m1",
                        type = MediaType.Image,
                        url = "https://example.social/m1.png",
                        previewUrl = null,
                        description = "a cat",
                        blurhash = null,
                        width = 10,
                        height = 20,
                    ),
                ),
            poll =
                Poll(
                    id = "p1",
                    options =
                        listOf(
                            PollOption(title = "yes", votesCount = 1),
                            PollOption(title = "no", votesCount = null),
                        ),
                    expiresAt = time,
                    isExpired = false,
                    isMultipleChoice = false,
                    votesCount = 1,
                    votersCount = 1,
                    ownVotes = listOf(0),
                    hasVoted = true,
                ),
            mentions = listOf(Handle("bob", "example.social")),
            tags = listOf("cats"),
            emojis = emptyList(),
            replyToId = null,
            repliesCount = 0,
            boostsCount = 0,
            favouritesCount = 0,
            isFavourited = false,
            isBoosted = false,
            isBookmarked = false,
            reactions = listOf(Reaction(emoji = "👍", url = null, count = 1, isMine = true)),
            boost = boost,
        )

    @Test
    fun `timeline key is the post id without a boost`() {
        assertEquals("100", post().timelineKey)
    }

    @Test
    fun `timeline key is the boost id with a boost`() {
        assertEquals("b9", post(Boost(id = "b9", by = author, createdAt = time)).timelineKey)
    }
}
