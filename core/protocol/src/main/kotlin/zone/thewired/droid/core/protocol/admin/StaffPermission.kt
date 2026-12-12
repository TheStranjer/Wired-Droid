package zone.thewired.droid.core.protocol.admin

/** One thing a server's staff member may do in the admin panel; a [StaffRole] holds the ones an account has. */
public enum class StaffPermission {
    /** Read reports and change their state, assignee and notes. */
    ManageReports,

    /** List accounts and act on them: activate, approve, change roles and policies, delete. */
    ManageUsers,

    /** Change or delete other people's posts. */
    ManagePosts,

    /** Change the server's configuration. */
    ManageConfig,

    /** Add, change and remove custom emoji. */
    ManageEmoji,

    /** Write the server's announcements. */
    ManageAnnouncements,

    /** Install and pick web frontends. */
    ManageFrontends,

    /** Follow and unfollow relays and other federation settings. */
    ManageRelays,

    /** Read the server's statistics. */
    ViewStats,

    /** Read the log of what moderators did. */
    ViewModerationLog,
}
