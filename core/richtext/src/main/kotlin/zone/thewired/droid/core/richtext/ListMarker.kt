package zone.thewired.droid.core.richtext

/** What stands before a list item: a bullet, or the item's number in an ordered list. */
public sealed interface ListMarker {
    /** The bullet of an unordered list. */
    public data object Bullet : ListMarker

    /** The number of an item of an ordered list. */
    public data class Number(
        /** The item's number, counted from the list's `start`. */
        val value: Int,
    ) : ListMarker
}
