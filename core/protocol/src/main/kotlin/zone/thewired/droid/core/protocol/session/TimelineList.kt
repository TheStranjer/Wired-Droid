package zone.thewired.droid.core.protocol.session

/** One of the reader's lists of accounts, which has its own timeline. */
public data class TimelineList(
    /** The server's id for the list. */
    val id: String,
    /** The list's title. */
    val title: String,
)
