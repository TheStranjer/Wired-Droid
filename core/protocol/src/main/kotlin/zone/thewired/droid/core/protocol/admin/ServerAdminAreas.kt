package zone.thewired.droid.core.protocol.admin

/** The admin areas that run the server itself, beyond its reports, accounts and posts. */
public interface ServerAdminAreas {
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

    /** The log of what staff did, for staff. */
    public val moderationLog: AdminModerationLogApi

    /** How the server's Connected ranking is doing, for admins. */
    public val connected: AdminConnectedApi
}
