package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * The discovery timeline this server offers in the switcher: Connected where it ranks one for the reader, else
 * trending posts where it has those, else none.
 */
internal fun Capabilities.discoveryKind(): TimelineKind? =
    when {
        has(Capability.ConnectedTimeline) -> TimelineKind.Connected
        has(Capability.TrendingPosts) -> TimelineKind.Trending
        else -> null
    }

/** Whether this is a discovery timeline, which only some servers offer. */
internal fun TimelineKind.isDiscovery(): Boolean = this == TimelineKind.Connected || this == TimelineKind.Trending
