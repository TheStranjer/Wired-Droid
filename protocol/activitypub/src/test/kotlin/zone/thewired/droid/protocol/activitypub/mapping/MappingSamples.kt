package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import kotlin.time.Instant

/** The server host every mapping test maps on behalf of. */
internal const val SAMPLE_HOST = "example.social"

/** The author of the shared fixtures' local account, as mapped on [SAMPLE_HOST]. */
internal val sampleAda =
    Author(
        id = "109301234567890123",
        handle = Handle("ada", SAMPLE_HOST),
        displayName = "Ada",
        avatarUrl = null,
        emojis = emptyList(),
        isBot = false,
        isLocked = false,
    )

/** The author of the fixtures' remote account `bob@social.example`. */
internal val sampleBob =
    sampleAda.copy(
        id = "109301234567890456",
        handle = Handle("bob", "social.example"),
        displayName = "Bob",
    )

/** The author of the fixtures' remote account `grace@social.example`. */
internal val sampleGrace =
    sampleAda.copy(id = "109777888999000111", handle = Handle("grace", "social.example"), displayName = "Grace")

/** Builds the post a fixture status maps to, with every field not given at its empty value. */
internal fun samplePost(
    id: String,
    url: String,
    author: Author,
    createdAt: String,
    content: String,
    visibility: Visibility = Visibility.Public,
): Post =
    Post(
        id = id,
        url = url,
        author = author,
        createdAt = Instant.parse(createdAt),
        editedAt = null,
        content = content,
        spoilerText = "",
        isSensitive = false,
        visibility = visibility,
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

/** The post `111222333444555666` by [sampleAda] that several fixtures refer to. */
internal fun sampleCompilersPost(): Post =
    samplePost(
        id = "111222333444555666",
        url = "https://wired.example/@ada/111222333444555666",
        author = sampleAda,
        createdAt = "2026-11-20T09:15:30Z",
        content = "<p>Compilers are just very strict poets.</p>",
    )
