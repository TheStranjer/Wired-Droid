package zone.thewired.droid.feature.timeline.impressions

/** One laid-out post of the list: its post id and where it sits, in pixels along the list. */
internal data class VisibleItem(
    /** The post's id on the reader's server. */
    val postId: String,
    /** Where the item starts. */
    val top: Int,
    /** How tall the item is. */
    val size: Int,
)

/** Whether at least half of this item lies between [viewportStart] and [viewportEnd]. */
internal fun VisibleItem.isHalfVisible(
    viewportStart: Int,
    viewportEnd: Int,
): Boolean {
    if (size <= 0) return false
    val shown = minOf(a = top + size, b = viewportEnd) - maxOf(a = top, b = viewportStart)
    return shown * 2 >= size
}
