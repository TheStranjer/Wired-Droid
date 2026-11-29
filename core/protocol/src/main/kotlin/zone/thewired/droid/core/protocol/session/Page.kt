package zone.thewired.droid.core.protocol.session

/**
 * One page of a list, newest first.
 */
public data class Page<out T>(
    /** The items on this page. */
    val items: List<T>,
    /** Where to continue for older items, or null at the end of the list. */
    val next: Cursor?,
    /** Where to continue for newer items, or null when there are none. */
    val previous: Cursor?,
)
