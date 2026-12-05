package zone.thewired.droid.core.nowplaying

/** What a player says it is playing, as it says it; nothing is cleaned yet. */
public data class RawTrack(
    /** The title field; may be blank. */
    val title: String,
    /** The artist field; blank when the player gave none. */
    val artist: String = "",
    /** The album field; blank when the player gave none. */
    val album: String = "",
    /** The album artist field; blank when the player gave none. */
    val albumArtist: String = "",
    /** How long the track plays, in milliseconds, or null when the player gave no length. */
    val lengthMillis: Long? = null,
    /** The composer field; blank when the player gave none. */
    val composer: String = "",
)

/**
 * Whether this and [other] are the same play: the same title, artist and album. The length is left out,
 * because players often fill it in a moment after the title.
 */
public fun RawTrack.isSamePlayAs(other: RawTrack): Boolean =
    title == other.title && artist == other.artist && album == other.album
