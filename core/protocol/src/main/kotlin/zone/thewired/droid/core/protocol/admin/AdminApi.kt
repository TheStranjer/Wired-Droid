package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.protocol.session.Outcome

/**
 * The server's moderation and administration, as the signed-in account may use them. Each area is gated by an
 * admin capability; a call the server cannot answer fails with `SessionError.Unsupported`.
 */
public interface AdminApi {
    /** Reports, for moderators. */
    public val reports: AdminReportsApi

    /** Accounts, for staff. */
    public val users: AdminUsersApi

    /** Single posts, for staff. */
    public val posts: AdminPostsApi

    /** The server's config. */
    public val config: AdminConfigApi

    /** The server's custom emoji packs, for admins. */
    public val emojiPacks: AdminEmojiPacksApi

    /** The server's announcements, for admins. */
    public val announcements: AdminAnnouncementsApi

    /** The server's web frontends, for admins. */
    public val frontends: AdminFrontendsApi

    /** The relays the server follows, for admins. */
    public val relays: AdminRelaysApi

    /** Numbers about the server, for admins. */
    public val stats: AdminStatsApi

    /** The account's staff role on its server; [StaffRole.NONE] for an ordinary account. */
    public suspend fun role(): Outcome<StaffRole>
}
