package zone.thewired.droid.core.nowplaying

/** How far one play has got, so that it can be kept and carried on later. */
public data class PlayProgress(
    /** What plays. */
    val track: RawTrack,
    /** How long it has played, in milliseconds. */
    val playedMillis: Long,
    /** Whether it already counted as a listen. */
    val isCounted: Boolean,
)
