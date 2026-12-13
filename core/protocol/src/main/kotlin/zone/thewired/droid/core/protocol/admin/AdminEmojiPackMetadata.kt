package zone.thewired.droid.core.protocol.admin

/** What an emoji pack says about itself; empty text means the pack says nothing. */
public data class AdminEmojiPackMetadata(
    /** What the pack is. */
    val description: String = "",
    /** The license its images are under. */
    val license: String = "",
    /** Where the pack comes from. */
    val homepage: String = "",
    /** An archive other servers may download the pack from instead. */
    val fallbackSource: String = "",
    /** Whether other servers may download the pack's files from this one. */
    val isShared: Boolean = false,
    /** Whether the pack can be downloaded at all: shared, or with a fallback archive. Read-only. */
    val isDownloadable: Boolean = false,
)
