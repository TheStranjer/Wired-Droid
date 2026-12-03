package zone.thewired.droid.core.nowplaying

import kotlin.time.Instant

/** A play that counted as a listen. */
public data class CompletedPlay(
    /** The package name of the player that played it. */
    val player: String,
    /** What played. */
    val track: RawTrack,
    /** How long it had played when it counted, in milliseconds. */
    val playedMillis: Long,
    /** When it counted. */
    val countedAt: Instant,
)
