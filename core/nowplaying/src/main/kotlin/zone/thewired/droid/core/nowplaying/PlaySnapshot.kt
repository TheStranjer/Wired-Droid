package zone.thewired.droid.core.nowplaying

/** What one player reports at one moment. */
public data class PlaySnapshot(
    /** The player's Android package name, such as `com.spotify.music`. */
    val player: String,
    /** What it is playing, or null when it reports nothing (or only a blank title). */
    val track: RawTrack?,
    /** Whether it is playing now, rather than paused, stopped or buffering. */
    val isPlaying: Boolean,
    /** Where in the track it is, in milliseconds, or null when it does not say. */
    val positionMillis: Long? = null,
    /** Whether it plays on another device (cast, a speaker group, Spotify Connect) rather than this phone. */
    val isRemote: Boolean = false,
)
