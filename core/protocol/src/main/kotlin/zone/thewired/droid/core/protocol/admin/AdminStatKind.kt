package zone.thewired.droid.core.protocol.admin

/** What an [AdminStat] counts. */
public enum class AdminStatKind {
    /** Public posts on the server, all-time. */
    PublicPosts,

    /** Unlisted posts, all-time. */
    UnlistedPosts,

    /** Followers-only posts, all-time. */
    FollowersOnlyPosts,

    /** Direct posts, all-time. */
    DirectPosts,

    /** Local users active in the period. */
    ActiveUsers,

    /** Local sign-ups in the period. */
    NewUsers,

    /** Interactions with local posts in the period. */
    Interactions,

    /** Reports filed in the period. */
    OpenedReports,

    /** Reports resolved in the period. */
    ResolvedReports,
}
