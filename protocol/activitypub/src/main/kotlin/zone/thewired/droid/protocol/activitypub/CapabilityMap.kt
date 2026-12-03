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
        )

    /** Every Pleroma-dialect server has these, advertised or not. */
    private val PLEROMA_ALWAYS = setOf(Capability.LocalOnlyPosts, Capability.SettingsStore)

    /** Every supported Mastodon has these. */
    private val MASTODON_ALWAYS = setOf(Capability.Editing, Capability.Polls, Capability.Streaming)

    /** The first Mastodon with the grouped notifications API. */
    private val MASTODON_GROUPED_NOTIFICATIONS = SoftwareVersion(major = 4, minor = 3, patch = 0)

    /** The first Mastodon that accepts quote posts. */
    private val MASTODON_QUOTES = SoftwareVersion(major = 4, minor = 5, patch = 0)

    /**
     * The capabilities of a [family] server at [version] (null when its version
     * string could not be read, which counts as current) advertising [features].
     */
    fun capabilitiesOf(
        family: BackendFamily,
        version: SoftwareVersion?,
        features: Set<String>,
    ): Capabilities = if (family.isPleromaDialect) pleroma(features) else mastodon(version)

    private fun pleroma(features: Set<String>): Capabilities =
        Capabilities(features.mapNotNull { PLEROMA_FEATURES[it] }.toSet() + PLEROMA_ALWAYS)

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
