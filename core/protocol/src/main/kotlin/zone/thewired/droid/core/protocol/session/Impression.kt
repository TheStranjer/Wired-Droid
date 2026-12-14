package zone.thewired.droid.core.protocol.session

/** What a reader did with one post of the Connected timeline, for the server to learn from. */
public data class Impression(
    /** The post's id on the reader's server. */
    val postId: String,
    /** How long the post was at least half on screen with the app in front, in milliseconds. */
    val dwellMillis: Long,
    /** Whether the reader opened the post's thread. */
    val isThreadOpened: Boolean = false,
    /** Whether the reader opened the post's media. */
    val isMediaOpened: Boolean = false,
    /** Whether the reader opened the author's profile. */
    val isProfileOpened: Boolean = false,
    /** Whether the reader opened a link in the post. */
    val isLinkOpened: Boolean = false,
)
