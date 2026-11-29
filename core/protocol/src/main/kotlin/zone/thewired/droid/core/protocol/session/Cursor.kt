package zone.thewired.droid.core.protocol.session

/**
 * A place in a paged list, handed back to the protocol module to get the next page.
 *
 * Opaque: only the protocol module that made it reads it.
 */
public data class Cursor(
    /** The protocol module's own text. */
    val value: String,
)
