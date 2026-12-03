package zone.thewired.droid.core.nowplaying

/** Last.fm's rule for when a play counts as a listen. */
public object ListenRule {
    /** A track this long or shorter never counts. */
    public const val MIN_LENGTH_MILLIS: Long = 30_000L

    /** A play counts after this long, however long the track is. */
    public const val MAX_WAIT_MILLIS: Long = 240_000L

    /**
     * How long a track of [lengthMillis] must play to count: half its length or [MAX_WAIT_MILLIS],
     * whichever is shorter. [MAX_WAIT_MILLIS] when the length is unknown (null, zero or less). Null when it
     * never counts, because it is [MIN_LENGTH_MILLIS] or shorter.
     */
    public fun thresholdMillis(lengthMillis: Long?): Long? =
        when {
            lengthMillis == null || lengthMillis <= 0 -> MAX_WAIT_MILLIS
            lengthMillis <= MIN_LENGTH_MILLIS -> null
            else -> minOf(a = lengthMillis / 2, b = MAX_WAIT_MILLIS)
        }

    /**
     * Whether a play of [lengthMillis] that ended after [playedMillis] counts then: only an unknown length
     * that ran 30 s or more.
     */
    public fun countsAtEnd(
        lengthMillis: Long?,
        playedMillis: Long,
    ): Boolean = (lengthMillis == null || lengthMillis <= 0) && playedMillis >= MIN_LENGTH_MILLIS
}
