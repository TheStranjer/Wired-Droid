package zone.thewired.droid.core.richtext

/** A list being walked: whether it numbers its items, and the number its next item gets. */
internal class OpenList(
    /** Whether the list is an `ol`. */
    private val isOrdered: Boolean,
    /** The number the next item of an `ol` gets. */
    private var next: Int,
) {
    /** The marker of the next item; moves the count on. */
    fun nextMarker(): ListMarker = if (isOrdered) ListMarker.Number(value = next).also { next++ } else ListMarker.Bullet
}
