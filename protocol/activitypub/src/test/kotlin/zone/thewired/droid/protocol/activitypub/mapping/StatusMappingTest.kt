package zone.thewired.droid.protocol.activitypub.mapping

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
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.EmojiReactionEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MentionEntity
import zone.thewired.droid.protocol.activitypub.api.entity.PleromaStatusEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.api.entity.TagEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatusMappingTest {
    private val host = "example.social"

    private val ada =
        Author(
            id = "109301234567890123",
            handle = Handle("ada", host),
            displayName = "Ada",
            avatarUrl = "https://wired.example/avatars/ada_static.png",
            emojis = emptyList(),
            isBot = false,
            isLocked = false,
        )

    private val first =
        MediaAttachment(
            id = "222000000000000001",
            type = MediaType.Image,
            url = "https://wired.example/system/media/original/lunch1.jpg",
            previewUrl = "https://wired.example/system/media/small/lunch1.jpg",
            description = "A bowl of ramen with a soft egg.",
            blurhash = "LEHV6nWB2yk8pyo0adR*.7kCMdnj",
            width = 1600,
            height = 1200,
        )

    private val second =
        MediaAttachment(
            id = "222000000000000002",
            type = MediaType.Image,
            url = "https://wired.example/system/media/original/lunch2.jpg",
            previewUrl = "https://wired.example/system/media/small/lunch2.jpg",
            description = null,
            blurhash = null,
            width = null,
            height = null,
        )

    private val poll =
        Poll(
            id = "333000000000000001",
            options = listOf(PollOption("Ramen", 7), PollOption("Pho", null), PollOption("Udon", 5)),
            expiresAt = Instant.parse("2026-11-28T18:00:00Z"),
            isExpired = false,
            isMultipleChoice = true,
            votesCount = 12,
            votersCount = 9,
            ownVotes = listOf(0, 2),
            hasVoted = true,
        )

    private val spoilers =
        PostFilter(
            id = "12",
            title = "spoilers",
            action = FilterAction.Warn,
            contexts = setOf(FilterContext.Home, FilterContext.Public),
        )

    private val politics =
        PostFilter(
            id = "13",
            title = "politics",
            action = FilterAction.Hide,
            contexts = setOf(FilterContext.Notifications, FilterContext.Thread, FilterContext.Account),
        )

    private val gore =
        PostFilter(id = "14", title = "gore", action = FilterAction.Warn, contexts = setOf(FilterContext.Home))

    private val articleCard =
        LinkCard(
            url = "https://example.org/article",
            title = "An article",
            description = "What it says",
            imageUrl = "https://files.example.social/cache/preview_cards/images/000/000/001/original/1.png",
            imageDescription = "A chart",
            providerName = "Example",
            kind = LinkCardKind.Link,
        )

    private fun fixture(name: String): StatusEntity =
        ApiJson.decodeFromString<StatusEntity>(Fixtures.read("api/$name.json"))

    private fun status(
        visibility: String = "public",
        createdAt: String = "2026-11-20T09:15:30.000Z",
    ): StatusEntity =
        StatusEntity(
            id = "1",
            createdAt = createdAt,
            account = AccountEntity(id = "2", username = "u", acct = "u"),
            visibility = visibility,
        )

    @Test
    fun `maps the plain status fixture`() {
        val expected =
            Post(
                id = "111222333444555666",
                url = "https://wired.example/@ada/111222333444555666",
                author = ada,
                createdAt = Instant.parse("2026-11-20T09:15:30Z"),
                editedAt = null,
                content =
                    """<p><span class="h-card"><a href="https://wired.example/@bob" """ +
                        """class="u-url mention">@<span>bob</span></a></span> """ +
                        """have you seen the new <a href="https://wired.example/tags/kotlin" """ +
                        """class="mention hashtag" rel="tag">#<span>kotlin</span></a> release? :blobcat:</p>""",
                spoilerText = "",
                isSensitive = false,
                visibility = Visibility.Public,
                media = emptyList(),
                poll = null,
                mentions = listOf(Handle("bob", host)),
                tags = listOf("kotlin"),
                emojis = listOf(CustomEmoji("blobcat", "https://wired.example/system/emojis/blobcat.png")),
                replyToId = "111222333444555000",
                replyTo = Handle("bob", host),
                repliesCount = 2,
                boostsCount = 5,
                favouritesCount = 17,
                isFavourited = true,
                isBoosted = false,
                isBookmarked = false,
                reactions = emptyList(),
                boost = null,
            )
        assertEquals(expected, fixture("status-plain").toPost(host))
    }

    @Test
    fun `maps the media and poll fixture`() {
        val expected =
            Post(
                id = "111222333444555777",
                url = "https://wired.example/@ada/111222333444555777",
                author = ada,
                createdAt = Instant.parse("2026-11-21T18:00:00Z"),
                editedAt = Instant.parse("2026-11-21T18:05:00Z"),
                content = "<p>Lunch photos, and a vote.</p>",
                spoilerText = "food, lunch",
                isSensitive = true,
                visibility = Visibility.Unlisted,
                media = listOf(first, second),
                poll = poll,
                mentions = emptyList(),
                tags = emptyList(),
                emojis = emptyList(),
                replyToId = null,
                repliesCount = 0,
                boostsCount = 1,
                favouritesCount = 4,
                isFavourited = false,
                isBoosted = false,
                isBookmarked = true,
                reactions = emptyList(),
                boost = null,
            )
        assertEquals(expected, fixture("status-media-poll").toPost(host))
    }

    @Test
    fun `maps the reblog fixture to the inner post with a boost`() {
        val grace =
            Author(
                id = "109777888999000111",
                handle = Handle("grace", "social.example"),
                displayName = "Grace Hopper",
                avatarUrl = "https://social.example/avatars/grace_static.png",
                emojis = emptyList(),
                isBot = false,
                isLocked = false,
            )
        val expected =
            Post(
                id = "444555666777888999",
                url = "https://social.example/@grace/444555666777888999",
                author = grace,
                createdAt = Instant.parse("2026-11-22T06:00:00Z"),
                editedAt = null,
                content = "<p>It is easier to ask forgiveness than permission.</p>",
                spoilerText = "",
                isSensitive = false,
                visibility = Visibility.Public,
                media = emptyList(),
                poll = null,
                mentions = emptyList(),
                tags = emptyList(),
                emojis = emptyList(),
                replyToId = null,
                repliesCount = 8,
                boostsCount = 40,
                favouritesCount = 130,
                isFavourited = false,
                isBoosted = true,
                isBookmarked = false,
                reactions = emptyList(),
                boost = Boost(id = "111222333444555888", by = ada, createdAt = Instant.parse("2026-11-22T07:30:00Z")),
            )
        val post = fixture("status-reblog").toPost(host)
        assertEquals(expected, post)
        assertEquals("111222333444555888", post.timelineKey)
    }

    @Test
    fun `maps the minimal status fixture with every default`() {
        val expected =
            Post(
                id = "555",
                url = null,
                author =
                    Author(
                        id = "7",
                        handle = Handle("min", "small.example"),
                        displayName = "",
                        avatarUrl = null,
                        emojis = emptyList(),
                        isBot = false,
                        isLocked = false,
                    ),
                createdAt = Instant.parse("2026-11-23T12:00:00Z"),
                editedAt = null,
                content = "",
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
        assertEquals(expected, fixture("status-minimal").toPost(host))
    }

    @Test
    fun `a pinned status maps as pinned`() {
        assertTrue(fixture("status-pinned").toPost(host).isPinned)
    }

    @Test
    fun `a status without the flag is not pinned`() {
        assertFalse(fixture("status-plain").toPost(host).isPinned)
    }

    @Test
    fun `maps the reactions fixture`() {
        val post = fixture("status-reactions").toPost(host)
        val expected =
            listOf(
                Reaction(emoji = "🔥", url = null, count = 3, isMine = true),
                Reaction(emoji = "blobcat", url = "https://wired.example/emoji/blobcat.png", count = 1, isMine = false),
            )
        assertEquals(expected, post.reactions)
        assertEquals(Visibility.Public, post.visibility)
        assertEquals("<p>shipped it</p>", post.content)
    }

    @Test
    fun `maps every visibility string`() {
        val expected =
            mapOf(
                "public" to Visibility.Public,
                "unlisted" to Visibility.Unlisted,
                "private" to Visibility.FollowersOnly,
                "direct" to Visibility.Direct,
                "local" to Visibility.LocalOnly,
                "Direct" to Visibility.Direct,
                "mutuals-only" to Visibility.Public,
                "" to Visibility.Public,
            )
        for ((text, visibility) in expected) {
            assertEquals(visibility, status(visibility = text).toPost(host).visibility, text)
        }
    }

    @Test
    fun `keeps a public status marked local public`() {
        val local = status().copy(pleroma = PleromaStatusEntity(isLocal = true))
        assertEquals(Visibility.Public, local.toPost(host).visibility)
    }

    @Test
    fun `maps unparseable times`() {
        val post = status(createdAt = "").copy(editedAt = "garbage").toPost(host)
        assertEquals(Instant.fromEpochSeconds(0), post.createdAt)
        assertNull(post.editedAt)
        assertNull(status().copy(editedAt = "").toPost(host).editedAt)
        assertEquals(Instant.fromEpochSeconds(0), status(createdAt = "nope").toPost(host).createdAt)
    }

    @Test
    fun `maps an unparseable boost time to the epoch`() {
        val outer = status(createdAt = "nope").copy(reblog = status())
        assertEquals(Instant.fromEpochSeconds(0), outer.toPost(host).boost?.createdAt)
    }

    @Test
    fun `maps mentions tags and reply id`() {
        val entity =
            status().copy(
                mentions = listOf(MentionEntity("1", "bob", "bob"), MentionEntity("2", "eve", "eve@Far.Example")),
                tags = listOf(TagEntity("kotlin"), TagEntity("android", "https://t")),
                inReplyToId = "77",
            )
        val post = entity.toPost(host)
        assertEquals(listOf(Handle("bob", host), Handle("eve", "far.example")), post.mentions)
        assertEquals(listOf("kotlin", "android"), post.tags)
        assertEquals("77", post.replyToId)
    }

    @Test
    fun `a self-reply names its own author`() {
        val entity = status().copy(inReplyToId = "9", inReplyToAccountId = "2")
        assertEquals(Handle("u", host), entity.toPost(host).replyTo)
    }

    @Test
    fun `a reply to an unmentioned account takes the dialect's acct`() {
        val entity =
            status().copy(
                inReplyToId = "9",
                inReplyToAccountId = "7",
                pleroma = PleromaStatusEntity(inReplyToAccountAcct = "carol@far.example"),
            )
        assertEquals(Handle("carol", "far.example"), entity.toPost(host).replyTo)
    }

    @Test
    fun `a local dialect acct lands on the local host`() {
        val entity =
            status().copy(
                inReplyToId = "9",
                inReplyToAccountId = "7",
                pleroma = PleromaStatusEntity(inReplyToAccountAcct = "dave"),
            )
        assertEquals(Handle("dave", host), entity.toPost(host).replyTo)
    }

    @Test
    fun `a reply whose target nobody names has no handle`() {
        val entity = status().copy(inReplyToId = "9", inReplyToAccountId = "7")
        assertNull(entity.toPost(host).replyTo)
    }

    @Test
    fun `maps reactions on the inner status of a boost`() {
        val inner = status().copy(pleroma = PleromaStatusEntity(emojiReactions = listOf(EmojiReactionEntity("x", 2))))
        val post = status().copy(reblog = inner).toPost(host)
        assertEquals(listOf(Reaction(emoji = "x", url = null, count = 2, isMine = false)), post.reactions)
    }

    @Test
    fun `maps the filters a server marked`() {
        val post = fixture("status-filtered-mastodon").toPost(SAMPLE_HOST)
        assertEquals(listOf(spoilers, politics, gore), post.filters)
    }

    @Test
    fun `every server family maps filters to the same shape`() {
        assertEquals(
            fixture("status-filtered-mastodon").toPost(SAMPLE_HOST).filters,
            fixture("status-filtered-wired").toPost(SAMPLE_HOST).filters,
        )
    }

    @Test
    fun `servers that mark nothing leave posts unfiltered`() {
        assertTrue(fixture("status-plain").toPost(SAMPLE_HOST).filters.isEmpty())
    }

    @Test
    fun `a boost carries the filters of the wrapper and of the boosted post once each`() {
        val post = fixture("status-reblog-filtered").toPost(SAMPLE_HOST)
        assertEquals(listOf(spoilers, politics), post.filters)
    }

    @Test
    fun `maps the card of a status`() {
        assertEquals(articleCard, fixture("status-card-mastodon").toPost(host).card)
    }

    @Test
    fun `every server family maps the card to the same shape`() {
        for (name in listOf("status-card-pleroma", "status-card-wired")) {
            assertEquals(articleCard, fixture(name).toPost(host).card, name)
        }
    }

    @Test
    fun `never keeps a card's markup`() {
        val expected = articleCard.copy(imageUrl = null, providerName = null, kind = LinkCardKind.Rich)
        val card = assertNotNull(fixture("status-card-rich").toPost(host).card)
        assertEquals(expected, card)
        assertFalse("iframe" in card.toString())
    }

    @Test
    fun `a status without a card has none`() {
        assertNull(fixture("status-plain").toPost(host).card)
    }

    @Test
    fun `a boost carries its post's card`() {
        val boost = status().copy(reblog = fixture("status-card-mastodon"))
        assertEquals(articleCard, boost.toPost(host).card)
    }
}
