package zone.thewired.droid.core.nowplaying

/** A listen as auto-scrobble will post it, read from what a player reported. */
public data class PlayedTrack(
    /** The title; never blank. */
    val title: String,
    /** The artist, or null when unknown. */
    val artist: String?,
    /** The album, or null when unknown. */
    val album: String?,
    /** The length in milliseconds, or null when unknown. */
    val lengthMillis: Long?,
    /** Whether the artist (or the split of the title) is a guess, so the reader should check it. */
    val isArtistGuessed: Boolean,
)
