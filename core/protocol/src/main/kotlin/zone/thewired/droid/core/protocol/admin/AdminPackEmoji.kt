package zone.thewired.droid.core.protocol.admin

/** One emoji in a pack. */
public data class AdminPackEmoji(
    /** The name it is used by, without colons. */
    val shortcode: String,
    /** Its file, relative to the pack's folder. */
    val fileName: String,
    /** Where its image is served. */
    val url: String,
)
