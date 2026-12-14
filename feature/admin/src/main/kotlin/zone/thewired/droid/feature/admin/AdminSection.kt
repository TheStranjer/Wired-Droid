package zone.thewired.droid.feature.admin

import androidx.annotation.StringRes
import zone.thewired.droid.core.protocol.Capability

/** One part of the admin panel, with its name and the capability the server and the account's role must have. */
public enum class AdminSection(
    /** The section's name on its button. */
    @param:StringRes internal val label: Int,
    /** What the account must have for the section to show. */
    public val capability: Capability,
) {
    /** Reports filed by users. */
    Reports(R.string.admin_section_reports, Capability.AdminReports),

    /** Accounts on and known to the server. */
    Users(R.string.admin_section_users, Capability.AdminUsers),

    /** The server's configuration. */
    Config(R.string.admin_section_config, Capability.AdminConfig),

    /** Custom emoji packs. */
    EmojiPacks(R.string.admin_section_emoji_packs, Capability.AdminEmojiPacks),

    /** The server's announcements. */
    Announcements(R.string.admin_section_announcements, Capability.AdminAnnouncements),

    /** Installed web frontends. */
    Frontends(R.string.admin_section_frontends, Capability.AdminFrontends),

    /** Relays the server follows. */
    Relays(R.string.admin_section_relays, Capability.AdminRelays),

    /** The server's statistics. */
    Stats(R.string.admin_section_stats, Capability.AdminStats),

    /** What moderators did. */
    ModerationLog(R.string.admin_section_moderation_log, Capability.AdminModerationLog),

    /** How the server's Connected ranking is doing. */
    Connected(R.string.admin_section_connected, Capability.AdminConnected),
}
