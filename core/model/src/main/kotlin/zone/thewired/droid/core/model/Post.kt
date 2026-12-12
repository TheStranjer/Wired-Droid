package zone.thewired.droid.core.model

import kotlin.time.Instant

/**
 * A post, as every screen sees it, whichever server it came from.
 */
public data class Post(
    /** The server's id for the post. */
    val id: String,
    /** The URL of the post's web page, or null when there is none. */
    val url: String?,
    /** The account that wrote the post. */
    val author: Author,
    /** When the post was written. */
    val createdAt: Instant,
    /** When the post was last edited, or null when it never was. */
    val editedAt: Instant?,
    /**
     * The post's HTML exactly as the server sent it.
     *
     * It is hostile and must only be shown through the rich-text renderer.
     */
    val content: String,
    /** The content warning text; empty when there is none. */
    val spoilerText: String,
    /** Whether the media should be hidden until the reader asks. */
    val isSensitive: Boolean,
    /** Who may see the post. */
    val visibility: Visibility,
    /** The attached files. */
    val media: List<MediaAttachment>,
    /** The attached poll, or null when there is none. */
    val poll: Poll?,
    /** The handles of the accounts the post mentions. */
    val mentions: List<Handle>,
    /** The hashtags, without the leading `#`. */
    val tags: List<String>,
    /** The custom emoji used in [content]. */
    val emojis: List<CustomEmoji>,
    /** The id of the post this one replies to, or null when it is not a reply. */
    val replyToId: String?,
    /**
     * The handle of the account this post replies to, or null when it is not a reply or the server did not
     * say whom it answers.
     */
    val replyTo: Handle? = null,
    /** The number of replies. */
    val repliesCount: Int,
    /** The number of boosts. */
    val boostsCount: Int,
    /** The number of favourites. */
    val favouritesCount: Int,
    /** How many posts quote this one, or null when the server does not say. */
    val quotesCount: Int? = null,
    /** Whether the signed-in account favourited the post. */
    val isFavourited: Boolean,
    /** Whether the signed-in account boosted the post. */
    val isBoosted: Boolean,
    /** Whether the signed-in account bookmarked the post. */
    val isBookmarked: Boolean,
    /** The emoji reactions on the post. */
    val reactions: List<Reaction>,
    /** The boost that brought the post into the timeline, or null when it appears on its own. */
    val boost: Boost?,
    /** What the post quotes, or null when it quotes nothing. */
    val quote: Quote? = null,
    /** The reader's content filters that match the post, in any context; empty when none does. */
    val filters: List<PostFilter> = emptyList(),
    /** Whether the author pinned the post to their profile; only known for the reader's own posts. */
    val isPinned: Boolean = false,
    /** The preview of the page the post links to, or null when it has none. */
    val card: LinkCard? = null,
    /**
     * The author's latest listen, to show beside the post, or null for none. Servers never send it with the
     * post: the app adds it where the account's server keeps listens.
     */
    val authorListen: Scrobble? = null,
    /**
     * Why the server's ranked discovery timeline picked the post, strongest first, at most three; empty on every
     * other timeline.
     */
    val connectedReasons: List<ConnectedReason> = emptyList(),
) {
    /** A key unique per timeline row, since the same post can appear once on its own and once boosted. */
    val timelineKey: String
        get() = boost?.id ?: id
}

/**
 * The filter that applies to this post in [context]: a hiding one wins over a warning one, and among equals the
 * first the server listed. Null when no filter applies there.
 */
public fun Post.filterIn(context: FilterContext): PostFilter? {
    val applying = filters.filter { context in it.contexts }
    return applying.firstOrNull { it.action == FilterAction.Hide } ?: applying.firstOrNull()
}
