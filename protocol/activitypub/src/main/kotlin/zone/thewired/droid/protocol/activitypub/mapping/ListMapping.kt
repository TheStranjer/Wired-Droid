package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.protocol.activitypub.api.entity.ListEntity

/** This entity as a [TimelineList]. */
internal fun ListEntity.toTimelineList(): TimelineList = TimelineList(id = id, title = title)
