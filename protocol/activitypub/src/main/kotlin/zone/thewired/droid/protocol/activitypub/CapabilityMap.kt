package zone.thewired.droid.protocol.activitypub

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability

/**
 * Turns what a server reports into [Capabilities] (decision 5). Servers of the
 * Pleroma dialect advertise their features in NodeInfo `metadata.features`;
 * Mastodon advertises none, so its capabilities follow from its version.
 */
internal object CapabilityMap {
    private val PLEROMA_FEATURES: Map<String, Capability> =
        mapOf(
            "pleroma_emoji_reactions" to Capability.EmojiReactions,
            "pleroma_custom_emoji_reactions" to Capability.CustomEmojiReactions,
            "quote_posting" to Capability.QuotePosting,
            "editing" to Capability.Editing,
            "pleroma_chat_messages" to Capability.ChatMessages,
            "polls" to Capability.Polls,
            "mastodon_api_streaming" to Capability.Streaming,
            "mastodon_api_grouped_notifications" to Capability.GroupedNotifications,
            "pleroma_explicit_addressing" to Capability.ExplicitAddressing,
            "wired:scrobble_source" to Capability.ScrobbleSource,
            "wired:connected_timeline" to Capability.ConnectedTimeline,
            "wired:peer_crawl" to Capability.AdminPeerCrawl,
            "wired:trends" to Capability.TrendingPosts,
            "wired:remote_emojis" to Capability.RemoteEmojis,
            "wired:connected_settings" to Capability.AdminConnected,
        )

    /** Every Pleroma-dialect server has these, advertised or not. */
    private val PLEROMA_ALWAYS = setOf(Capability.LocalOnlyPosts, Capability.SettingsStore)

    /**
     * Every Pleroma-dialect server has the Pleroma admin API; the account's role decides what it may use.
     * Frontends are granted apart: Wired hosts none.
     */
    private val PLEROMA_ADMIN =
        setOf(
            Capability.AdminReports,
            Capability.AdminUsers,
            Capability.AdminPosts,
            Capability.AdminConfig,
            Capability.AdminEmojiPacks,
            Capability.AdminAnnouncements,
            Capability.AdminRelays,
            Capability.AdminStats,
            Capability.AdminModerationLog,
        )

    /** The Pleroma-dialect servers that keep listens; Akkoma removed scrobbling. */
    private val SCROBBLING_FAMILIES = setOf(BackendFamily.Wired, BackendFamily.Pleroma)

    /** The Pleroma-dialect servers that install web frontends; Wired hosts none. */
    private val FRONTEND_FAMILIES = setOf(BackendFamily.Pleroma, BackendFamily.Akkoma)

    /** Every supported Mastodon has these. */
    private val MASTODON_ALWAYS =
        setOf(
            Capability.Editing,
            Capability.Polls,
            Capability.Streaming,
            Capability.FilterGroups,
            Capability.HomeMarker,
            Capability.AdminReports,
            Capability.AdminUsers,
            Capability.AdminStats,
            Capability.TrendingPosts,
        )

    /** Wired has these on top of the Pleroma dialect, whose other servers mark only notifications. */
    private val WIRED_ALWAYS = setOf(Capability.FilterGroups, Capability.HomeMarker)

    /** The first Mastodon with the grouped notifications API. */
    private val MASTODON_GROUPED_NOTIFICATIONS = SoftwareVersion(major = 4, minor = 3, patch = 0)

    /** The first Mastodon that accepts quote posts. */
    private val MASTODON_QUOTES = SoftwareVersion(major = 4, minor = 5, patch = 0)

    /** The post format that means Markdown. */
    private const val MARKDOWN_FORMAT = "text/markdown"

    /**
     * The capabilities of a [family] server at [version] (null when its version string could not be read,
     * which counts as current) advertising [features] and accepting posts in [postFormats].
     */
    fun capabilitiesOf(
        family: BackendFamily,
        version: SoftwareVersion?,
        features: Set<String>,
        postFormats: Set<String> = emptySet(),
    ): Capabilities {
        val base = if (family.isPleromaDialect) pleroma(family, features) else mastodon(version)
        return if (MARKDOWN_FORMAT in postFormats) Capabilities(base.features + Capability.MarkdownPosts) else base
    }

    private fun pleroma(
        family: BackendFamily,
        features: Set<String>,
    ): Capabilities {
        val advertised = features.mapNotNull { PLEROMA_FEATURES[it] }.toSet()
        val extra = if (family == BackendFamily.Wired) WIRED_ALWAYS else emptySet()
        val listens = if (family in SCROBBLING_FAMILIES) setOf(Capability.Scrobbles) else emptySet()
        val frontends = if (family in FRONTEND_FAMILIES) setOf(Capability.AdminFrontends) else emptySet()
        return Capabilities(advertised + PLEROMA_ALWAYS + PLEROMA_ADMIN + extra + listens + frontends)
    }

    private fun mastodon(version: SoftwareVersion?): Capabilities =
        Capabilities(
            buildSet {
                addAll(MASTODON_ALWAYS)
                if (atLeast(version, MASTODON_GROUPED_NOTIFICATIONS)) add(Capability.GroupedNotifications)
                if (atLeast(version, MASTODON_QUOTES)) add(Capability.QuotePosting)
            },
        )

    private fun atLeast(
        version: SoftwareVersion?,
        minimum: SoftwareVersion,
    ): Boolean = version == null || version >= minimum
}
