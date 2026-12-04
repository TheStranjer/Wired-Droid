package zone.thewired.droid.core.protocol.session

/** Which of an account's posts a profile page lists. */
public enum class AccountPostsFilter {
    /** Its own posts and boosts, without its replies. */
    Posts,

    /** Everything it wrote and boosted, replies included. */
    WithReplies,

    /** Only its posts with media attached. */
    Media,

    /** Only the posts it pinned to its profile. */
    Pinned,
}
