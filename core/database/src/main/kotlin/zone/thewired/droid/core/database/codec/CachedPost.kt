package zone.thewired.droid.core.database.codec

import kotlinx.serialization.Serializable

/** The cached form of a post. */
@Serializable
internal data class CachedPost(
    /** The server's id for the post. */
    val id: String,
    /** The URL of the post's web page, or null. */
    val url: String?,
    /** The account that wrote the post. */
    val author: CachedAuthor,
    /** When the post was written, as ISO 8601 text. */
    val createdAt: String,
    /** When the post was last edited, as ISO 8601 text, or null. */
    val editedAt: String?,
    /** The post's HTML as the server sent it; still hostile. */
    val content: String,
    /** The content warning text. */
    val spoilerText: String,
    /** Whether the media is hidden until asked for. */
    val isSensitive: Boolean,
    /** The visibility's enum name. */
    val visibility: String,
    /** The attached files. */
    val media: List<CachedMedia>,
    /** The attached poll, or null. */
    val poll: CachedPoll?,
    /** The handles the post mentions. */
    val mentions: List<CachedHandle>,
    /** The hashtags. */
    val tags: List<String>,
    /** The custom emoji of the content. */
    val emojis: List<CachedEmoji>,
    /** The id of the post this one replies to, or null. */
    val replyToId: String?,
    /** The handle this post replies to, or null. */
    val replyTo: CachedHandle?,
    /** The number of replies. */
    val repliesCount: Int,
    /** The number of boosts. */
    val boostsCount: Int,
    /** The number of favourites. */
    val favouritesCount: Int,
    /** Whether the signed-in account favourited the post. */
    val isFavourited: Boolean,
    /** Whether the signed-in account boosted the post. */
    val isBoosted: Boolean,
    /** Whether the signed-in account bookmarked the post. */
    val isBookmarked: Boolean,
    /** The emoji reactions. */
    val reactions: List<CachedReaction>,
    /** The boost that brought the post in, or null. */
    val boost: CachedBoost?,
    /** What the post quotes, or null. */
    val quote: CachedQuote?,
    /** The content filters that match the post. */
    val filters: List<CachedFilter> = emptyList(),
    /** Whether the author pinned the post. */
    val isPinned: Boolean = false,
    /** The link preview, or null. */
    val card: CachedCard? = null,
)
