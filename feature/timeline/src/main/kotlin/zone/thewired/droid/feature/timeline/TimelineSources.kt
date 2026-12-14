package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.data.connected.ConnectedPreferencesRepository
import zone.thewired.droid.core.data.connected.SeenPosts
import zone.thewired.droid.core.data.ranking.DeviceConnectedFeed
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.data.timeline.HomeMarkerSync
import zone.thewired.droid.core.data.timeline.TimelineAnchors
import zone.thewired.droid.core.data.timeline.TimelineCache
import javax.inject.Inject
import kotlin.time.Clock

/** Where a timeline's posts come from besides the server's pages: live updates and the saved home timeline. */
public data class TimelineSources
    @Inject
    constructor(
        /** The live updates of every signed-in account. */
        public val hub: StreamHub,
        /** The saved timelines, shown before the server answers and when it cannot be reached. */
        public val cache: TimelineCache,
        /** Where the reader was in the saved home timeline. */
        public val anchors: TimelineAnchors,
        /** Where the reader was in the home timeline, as the server keeps it for the account's clients. */
        public val markers: HomeMarkerSync,
        /** Every account's Connected preferences, shared with the settings. */
        public val connected: ConnectedPreferencesRepository,
        /** Which timeline each account opens on. */
        public val defaults: DefaultTimelines,
        /** What the time is, for measuring how long posts stay in view. */
        public val clock: Clock,
        /** The Connected timeline ranked on the phone, for readers who chose it. */
        public val device: DeviceConnectedFeed,
        /** Which Connected posts each account has seen. */
        public val seen: SeenPosts,
    )
