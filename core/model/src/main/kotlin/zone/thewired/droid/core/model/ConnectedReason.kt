package zone.thewired.droid.core.model

/** Why the server's ranked discovery timeline picked a post for the reader. */
public sealed interface ConnectedReason {
    /** The reader follows the post's author. */
    public data object Followed : ConnectedReason

    /** The reader often talks with, favourites or boosts the post's author. */
    public data object Affinity : ConnectedReason

    /** Accounts the reader follows engaged with the post. */
    public data class SocialProof(
        /** How many accounts the reader follows engaged with it; at least 1. */
        val count: Int,
    ) : ConnectedReason

    /** The post carries a tag the reader follows or uses. */
    public data class Tag(
        /** The tag, without the leading `#`. */
        val name: String,
    ) : ConnectedReason

    /** The post is trending. */
    public data class Trending(
        /** The server it trends on, or null when it trends on the reader's own server. */
        val domain: String?,
    ) : ConnectedReason

    /** The server picked the post to show the reader something new. */
    public data object Exploration : ConnectedReason

    /** The post's author is new to the reader. */
    public data object NewAuthor : ConnectedReason

    /** The post is like posts the reader liked, in its words or its pictures. */
    public data object Similar : ConnectedReason
}
