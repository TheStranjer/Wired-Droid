package zone.thewired.droid.core.ui.post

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
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.Visibility
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Posts, polls and media for the post card tests. */
object PostFixtures {
    /** The address of the post [quoteFallback] quotes. */
    const val QUOTED_URL: String = "https://detroitriotcity.com/objects/377849fb-c4fd-4732-a9fb-85260170001c"

    /** The moment the cards are drawn at. */
    val now: Instant = Instant.fromEpochSeconds(1_700_000_000L)

    /** A named author with no avatar, so no image is loaded. */
    val lain: Author =
        Author(
            id = "1",
            handle = Handle(user = "lain", host = "wired.test"),
            displayName = "Lain",
            avatarUrl = null,
            emojis = emptyList(),
            isBot = false,
            isLocked = false,
        )

    /** An author whose display name holds a custom emoji. */
    val erin: Author =
        lain.copy(
            id = "3",
            handle = Handle(user = "erin", host = "wired.test"),
            displayName = "Erin :blob-cat:",
            emojis = listOf(CustomEmoji(shortcode = "blob-cat", url = "https://wired.test/blob-cat.png")),
        )

    /** An author who has not set a display name. */
    val nameless: Author = lain.copy(id = "2", handle = Handle(user = "bot", host = "wired.test"), displayName = "")

    /** A listen by Lain five minutes before [now], with a link. */
    val listen: Scrobble =
        Scrobble(
            id = "l1",
            account = lain,
            title = "Duvet",
            artist = "bôa",
            album = null,
            lengthMillis = 205_000,
            externalLink = "https://music.example/duvet",
            createdAt = now - 5.minutes,
        )

    /** A link card with an image. */
    val card: LinkCard =
        LinkCard(
            url = "https://example.org/article",
            title = "An article",
            description = "What it says",
            imageUrl = "https://example.org/preview.png",
            imageDescription = "A chart",
            providerName = "Example",
            kind = LinkCardKind.Link,
        )

    /** A filter of the reader's that matched, for [action], applying at home. */
    fun filter(action: FilterAction): PostFilter =
        PostFilter(id = "f1", title = "spoilers", action = action, contexts = setOf(FilterContext.Home))

    /** A plain public post by [lain], five minutes old, with 2 replies, 3 boosts and 4 favourites. */
    fun post(): Post =
        Post(
            id = "p1",
            url = "https://wired.test/p1",
            author = lain,
            createdAt = now - 5.minutes,
            editedAt = null,
            content = "<p>Plain body</p>",
            spoilerText = "",
            isSensitive = false,
            visibility = Visibility.Public,
            media = emptyList(),
            poll = null,
            mentions = emptyList(),
            tags = emptyList(),
            emojis = emptyList(),
            replyToId = null,
            repliesCount = 2,
            boostsCount = 3,
            favouritesCount = 4,
            isFavourited = false,
            isBoosted = false,
            isBookmarked = false,
            reactions = emptyList(),
            boost = null,
        )

    /** A post by [erin], with the id "q1", for a quote to show. */
    fun quoted(): Post =
        post().copy(id = "q1", author = erin, createdAt = now - 2.minutes, content = "<p>Quoted body</p>")

    /** A post whose content ends with the fallback line of a quote, as a server sends it. */
    fun quoteFallback(): Post =
        post().copy(
            content =
                "<p>Not only have the markets been rigged</p>" +
                    """<p class="quote-inline">RE: <a href="$QUOTED_URL" rel="ugc nofollow noopener noreferrer">""" +
                    "detroitriotcity.com/objects/37…</a></p>",
            card =
                card.copy(
                    url = QUOTED_URL,
                    title = "Judge Dread (@judgedread@detroitriotcity.com)",
                    description = "",
                    providerName = "detroitriotcity.com",
                ),
        )

    /** A post that carries [quote]. */
    fun quoting(quote: Quote): Post = post().copy(quote = quote)

    /** [post] boosted by [booster]. */
    fun boosted(booster: Author = nameless): Post =
        post().copy(boost = Boost(id = "b1", by = booster, createdAt = now - 1.minutes))

    /** [count] image attachments described "pic 0", "pic 1" and so on. */
    fun media(count: Int): List<MediaAttachment> =
        List(count) { index ->
            MediaAttachment(
                id = "m$index",
                type = MediaType.Image,
                url = "https://wired.test/m$index.png",
                previewUrl = null,
                description = "pic $index",
                blurhash = null,
                width = null,
                height = null,
            )
        }

    /** A poll with the options alpha, beta and gamma and nothing voted yet. */
    fun poll(
        isMultipleChoice: Boolean = false,
        counts: List<Int?> = listOf(null, null, null),
    ): Poll =
        Poll(
            id = "poll1",
            options = listOf("alpha", "beta", "gamma").mapIndexed { i, title -> PollOption(title, counts[i]) },
            expiresAt = null,
            isExpired = false,
            isMultipleChoice = isMultipleChoice,
            votesCount = counts.sumOf { it ?: 0 },
            votersCount = null,
            ownVotes = emptyList(),
            hasVoted = false,
        )

    /** A reaction by someone else, and one by the signed-in account. */
    fun reactions(): List<Reaction> =
        listOf(
            Reaction(emoji = "🔥", url = null, count = 3, isMine = false),
            Reaction(emoji = "👍", url = null, count = 1, isMine = true),
        )
}
