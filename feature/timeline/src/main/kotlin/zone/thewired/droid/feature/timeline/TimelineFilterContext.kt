package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.TimelineKind

/**
 * Where the reader's content filters apply to this timeline: home for the home and list timelines, public for the
 * local, federated, hashtag, Connected and trending timelines, and nowhere (null) for bookmarks, which the reader
 * chose to keep.
 */
internal fun TimelineKind.filterContext(): FilterContext? =
    when (this) {
        TimelineKind.Home, is TimelineKind.List -> FilterContext.Home

        TimelineKind.Local, TimelineKind.Federated, is TimelineKind.Hashtag, TimelineKind.Connected,
        TimelineKind.Trending,
        -> FilterContext.Public

        TimelineKind.Bookmarks -> null
    }
