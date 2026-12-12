package zone.thewired.droid.core.protocol.session

/**
 * Which list of posts to read.
 */
public sealed interface TimelineKind {
    /** The posts of the accounts the user follows. */
    public data object Home : TimelineKind

    /** The public posts of the user's own server. */
    public data object Local : TimelineKind

    /** The public posts the user's server knows of, from every server. */
    public data object Federated : TimelineKind

    /** The posts the user bookmarked. */
    public data object Bookmarks : TimelineKind

    /** The server's ranked discovery timeline for the reader: posts it thinks the reader will want, with reasons. */
    public data object Connected : TimelineKind

    /** The posts trending on the reader's server. */
    public data object Trending : TimelineKind

    /** The posts with one hashtag. */
    public data class Hashtag(
        /** The hashtag, without the leading `#`. */
        val name: String,
    ) : TimelineKind

    /** The posts of the accounts on one of the reader's lists. */
    public data class List(
        /** The server's id for the list. */
        val id: String,
        /** The list's title, for headers. */
        val title: String,
    ) : TimelineKind
}
