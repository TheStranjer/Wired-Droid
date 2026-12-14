package zone.thewired.droid.feature.timeline

import zone.thewired.droid.feature.timeline.impressions.VisibleItem

/** The list was laid out with [items] between [viewportStart] and [viewportEnd]. */
internal fun TimelineViewModel.onListLayout(
    items: List<VisibleItem>,
    viewportStart: Int,
    viewportEnd: Int,
) {
    impressions.onLayout(items = items, viewportStart = viewportStart, viewportEnd = viewportEnd)
}

/** The app came to the front ([isInFront] true) or went to the background. */
public fun TimelineViewModel.onAppForeground(isInFront: Boolean) {
    impressions.onForeground(isInFront)
}
