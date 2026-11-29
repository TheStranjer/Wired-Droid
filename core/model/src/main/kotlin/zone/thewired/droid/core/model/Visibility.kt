package zone.thewired.droid.core.model

/**
 * Who may see a post.
 */
public enum class Visibility {
    /** Anyone, listed on public timelines. */
    Public,

    /** Anyone with the link, but left off public timelines. */
    Unlisted,

    /** Only the author's followers. */
    FollowersOnly,

    /** Only the people mentioned. */
    Direct,

    /** Only accounts on the author's own server. */
    LocalOnly,
}
