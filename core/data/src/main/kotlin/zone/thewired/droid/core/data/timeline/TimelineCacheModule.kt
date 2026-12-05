package zone.thewired.droid.core.data.timeline

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Provides the timeline cache. */
@Module
@InstallIn(SingletonComponent::class)
internal interface TimelineCacheModule {
    /** The cache features keep timelines in. */
    @Binds
    fun timelineCache(cache: RoomTimelineCache): TimelineCache

    /** Where features keep the reader's place in a saved timeline. */
    @Binds
    fun timelineAnchors(anchors: RoomTimelineAnchors): TimelineAnchors
}
