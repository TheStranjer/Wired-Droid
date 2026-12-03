package zone.thewired.droid.core.model

/** Which of a post's engagements a list of accounts shows. */
public enum class EngagementKind {
    /** The accounts that favourited the post. */
    Favourites,

    /** The accounts that boosted the post. */
    Boosts,

    /** The authors of the posts that quote the post. */
    Quotes,

    /** The accounts that reacted to the post, grouped by emoji. */
    Reactions,
}
