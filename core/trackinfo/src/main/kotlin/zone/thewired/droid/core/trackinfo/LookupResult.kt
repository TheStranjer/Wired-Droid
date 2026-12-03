package zone.thewired.droid.core.trackinfo

/** What looking up one link came to. */
public sealed interface LookupResult {
    /** The link plays [guess]. */
    public data class Found(
        /** What it seems to play. */
        val guess: TrackGuess,
    ) : LookupResult

    /** No lookup knows this kind of link, or it is not a web link at all. */
    public data object NotHandled : LookupResult

    /** A lookup knew the link but could not read it: [detail] says why, for logs only. */
    public data class Failed(
        /** Why, for logs; never shown as is. */
        val detail: String,
    ) : LookupResult
}
