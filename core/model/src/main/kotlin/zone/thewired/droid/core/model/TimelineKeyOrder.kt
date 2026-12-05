package zone.thewired.droid.core.model

/**
 * Orders timeline entry ids ([Post.timelineKey]) from oldest to newest: the longer id is the newer one, and
 * ids of one length compare character by character. That holds for decimal numbers and for fixed-width ids
 * that start with the time they were made.
 */
public object TimelineKeyOrder : Comparator<String> {
    /** Negative when [a] is older than [b], positive when it is newer, zero when they are the same. */
    override fun compare(
        a: String,
        b: String,
    ): Int = if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)
}

/** Whether [key] is a newer entry than [than]; any entry is newer than none. */
public fun TimelineKeyOrder.isNewer(
    key: String,
    than: String?,
): Boolean = than == null || compare(a = key, b = than) > 0
