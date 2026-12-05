package zone.thewired.droid.core.model

import kotlin.time.Instant

/** One listen an account posted: what played, by whom, and when it was posted. */
public data class Scrobble(
    /** The server's id for the listen. */
    val id: String,
    /** The account that listened. */
    val account: Author,
    /** The title of what played. */
    val title: String,
    /** The artist, or null when none was given. */
    val artist: String?,
    /** The album, or null when none was given. */
    val album: String?,
    /** How long it plays, in milliseconds, or null when not given. */
    val lengthMillis: Long?,
    /** A web address for what played, or null when none was given. */
    val externalLink: String?,
    /** When the listen was posted. */
    val createdAt: Instant,
    /** The name of the app it was played in, or null when none was given. */
    val source: String? = null,
)
