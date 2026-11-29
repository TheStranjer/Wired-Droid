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

    /** The posts with one hashtag. */
    public data class Hashtag(
        /** The hashtag, without the leading `#`. */
        val name: String,
    ) : TimelineKind
}
