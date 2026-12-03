package zone.thewired.droid.core.nowplaying

import kotlin.time.Instant

/** A player that is playing on this phone now, and since when. */
public data class PlayingPlayer(
    /** Its package name. */
    val packageName: String,
    /** When it started playing. */
    val startedAt: Instant,
)
