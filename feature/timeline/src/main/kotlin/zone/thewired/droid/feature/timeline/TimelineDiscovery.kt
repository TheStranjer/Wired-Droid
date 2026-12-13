package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * The discovery timeline this server offers in the switcher: Connected where it ranks one and the reader did not
 * turn it off ([consent]), else trending posts where it has those, else none.
 */
internal fun Capabilities.discoveryKind(consent: ConnectedConsent?): TimelineKind? =
    when {
        has(Capability.ConnectedTimeline) && consent != ConnectedConsent.Off -> TimelineKind.Connected
        has(Capability.TrendingPosts) -> TimelineKind.Trending
        else -> null
    }

/** Whether this is a discovery timeline, which only some servers offer. */
internal fun TimelineKind.isDiscovery(): Boolean = this == TimelineKind.Connected || this == TimelineKind.Trending
