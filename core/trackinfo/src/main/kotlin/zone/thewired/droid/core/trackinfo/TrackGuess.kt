package zone.thewired.droid.core.trackinfo

/** What a link seems to play, for the reader to check before posting. */
public data class TrackGuess(
    /** The title; never blank. */
    val title: String,
    /** The artist, or null when unknown. */
    val artist: String? = null,
    /** The album, or null when unknown. */
    val album: String? = null,
    /** The length in milliseconds, or null when unknown. */
    val lengthMillis: Long? = null,
    /** The link the guess is for, as it should be posted. */
    val externalLink: String,
    /** Whether [artist] was guessed (e.g. from a channel name or a split title) rather than read from music data. */
    val isArtistGuessed: Boolean = false,
    /** The name of the lookup that made the guess, for logs. */
    val source: String,
)
