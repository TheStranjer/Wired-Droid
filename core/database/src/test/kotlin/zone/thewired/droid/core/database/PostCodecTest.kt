package zone.thewired.droid.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Boost
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.LinkCard
import zone.thewired.droid.core.model.LinkCardKind
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.model.MediaType
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.PostFilter
import zone.thewired.droid.core.model.Quote
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Instant

/** Tests [PostCodec]. */
class PostCodecTest {
    /** A row as written before filters, pins and cards existed. */
    private val oldRow =
        """{"id":"7","url":null""" +
            ""","author":{"id":"1","handle":{"user":"lain","host":"example.com"}""" +
            ""","displayName":"Lain","avatarUrl":null,"emojis":[],"isBot":false,"isLocked":false}""" +
            ""","createdAt":"2023-11-14T22:13:20Z","editedAt":null""" +
            ""","content":"<p>hi</p>","spoilerText":"","isSensitive":false""" +
            ""","visibility":"Public","media":[],"poll":null,"mentions":[],"tags":[]""" +
            ""","emojis":[],"replyToId":null,"replyTo":null,"repliesCount":0,"boostsCount":0""" +
            ""","favouritesCount":0,"isFavourited":false,"isBoosted":false,"isBookmarked":false""" +
            ""","reactions":[],"boost":null,"quote":null}"""

    @Test
    fun `round-trips a plain post`() {
        assertRoundTrips(SampleData.post())
    }

    @Test
    fun `round-trips a post with every field set`() {
        assertRoundTrips(fullPost())
    }

    @Test
    fun `round-trips every quote state`() {
        listOf(Quote.Pending, Quote.Removed, Quote.Hidden, null).forEach { quote ->
            assertRoundTrips(SampleData.post().copy(quote = quote))
        }
    }

    @Test
    fun `round-trips every visibility and media type`() {
        Visibility.entries.forEach { visibility ->
            assertRoundTrips(SampleData.post().copy(visibility = visibility))
        }
        val media = MediaType.entries.map { media(it) }
        assertRoundTrips(SampleData.post().copy(media = media))
    }

    @Test
    fun `round-trips every card kind and filter context`() {
        LinkCardKind.entries.forEach { kind ->
            assertRoundTrips(SampleData.post().copy(card = card().copy(kind = kind)))
        }
        val filter =
            PostFilter(id = "1", title = "all", action = FilterAction.Warn, contexts = FilterContext.entries.toSet())
        assertRoundTrips(SampleData.post().copy(filters = listOf(filter)))
    }

    @Test
    fun `decodes text without the newer fields`() {
        assertEquals(oldPost(), PostCodec.decode(oldRow))
    }

    @Test
    fun `ignores fields it does not know`() {
        val newer = oldRow.replaceFirst("{", """{"future":1,""")

        assertEquals(oldPost(), PostCodec.decode(newer))
    }

    @Test
    fun `answers null for text that is not a cached post`() {
        assertNull(PostCodec.decode("garbage"))
        assertNull(PostCodec.decode("{}"))
    }

    @Test
    fun `answers null for an unknown enum`() {
        val text = PostCodec.encode(SampleData.post()).replace("Public", "Secret")

        assertNull(PostCodec.decode(text))
    }

    @Test
    fun `answers null for a refused handle`() {
        val text = PostCodec.encode(SampleData.post()).replace("friend", "not valid!")

        assertNull(PostCodec.decode(text))
    }

    @Test
    fun `an unknown quote kind decodes as hidden`() {
        val text = PostCodec.encode(SampleData.post().copy(quote = Quote.Pending)).replace("pending", "mystery")

        assertEquals(Quote.Hidden, PostCodec.decode(text)?.quote)
    }

    @Test
    fun `a shown quote without its post decodes as hidden`() {
        val text = PostCodec.encode(SampleData.post().copy(quote = Quote.Pending)).replace("pending", "shown")

        assertEquals(Quote.Hidden, PostCodec.decode(text)?.quote)
    }

    private fun assertRoundTrips(post: Post) {
        assertEquals(post, PostCodec.decode(PostCodec.encode(post)))
    }

    private fun oldPost(): Post =
        Post(
            id = "7",
            url = null,
            author = oldAuthor(),
            createdAt = Instant.parse("2023-11-14T22:13:20Z"),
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

    private fun oldAuthor(): Author =
        Author(
            id = "1",
            handle = Handle("lain", "example.com"),
            displayName = "Lain",
            avatarUrl = null,
            emojis = emptyList(),
            isBot = false,
            isLocked = false,
        )

    private fun fullPost(): Post {
        val quoted = SampleData.post(id = "2").copy(quote = Quote.Removed)
        return SampleData.post().copy(
            url = "https://example.com/full",
            editedAt = Instant.parse("2024-01-02T03:04:05.678Z"),
            spoilerText = "spoiler",
            isSensitive = true,
            visibility = Visibility.FollowersOnly,
            media = listOf(media(MediaType.Video), media(MediaType.Audio)),
            poll = poll(),
            mentions = listOf(Handle("alice", "example.com"), Handle("bob", "example.org")),
            tags = listOf("one", "two"),
            emojis = listOf(hiddenEmoji()),
            replyToId = "99",
            replyTo = Handle("carol", "example.com"),
            isFavourited = true,
            isBoosted = true,
            isBookmarked = true,
            reactions = reactions(),
            boost = Boost("b1", SampleData.author(id = "3"), Instant.parse("2024-02-03T04:05:06Z")),
            quote = Quote.Shown(quoted),
            filters = filters(),
            isPinned = true,
            card = card(),
        )
    }

    private fun media(type: MediaType): MediaAttachment =
        MediaAttachment(
            id = "media-${type.name}",
            type = type,
            url = "https://example.com/file",
            previewUrl = "https://example.com/preview",
            description = "alt",
            blurhash = "LEHV6nWB2yk8",
            width = 320,
            height = 200,
        )

    private fun poll(): Poll =
        Poll(
            id = "p1",
            options = listOf(PollOption("a", 4), PollOption("b", null)),
            expiresAt = Instant.parse("2024-03-04T05:06:07Z"),
            isExpired = true,
            isMultipleChoice = true,
            votesCount = 4,
            votersCount = 3,
            ownVotes = listOf(0, 1),
            hasVoted = true,
        )

    private fun hiddenEmoji(): CustomEmoji =
        CustomEmoji(
            shortcode = "cat",
            url = "https://example.com/cat.png",
            category = "animals",
            isVisibleInPicker = false,
        )

    private fun reactions(): List<Reaction> =
        listOf(
            Reaction(emoji = "blobcat", url = "https://example.com/blobcat.png", count = 2, isMine = true),
            Reaction(emoji = "🔥", url = null, count = 1, isMine = false),
        )

    private fun filters(): List<PostFilter> =
        listOf(
            PostFilter(
                id = "1",
                title = "warned",
                action = FilterAction.Warn,
                contexts = setOf(FilterContext.Public, FilterContext.Home),
            ),
            PostFilter(id = "2", title = "hidden", action = FilterAction.Hide, contexts = setOf(FilterContext.Thread)),
        )

    private fun card(): LinkCard =
        LinkCard(
            url = "https://example.org/article",
            title = "An article",
            description = "What it says",
            imageUrl = "https://example.org/image.png",
            imageDescription = "A chart",
            providerName = "Example",
            kind = LinkCardKind.Video,
        )
}
