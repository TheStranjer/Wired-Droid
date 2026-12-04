package zone.thewired.droid.core.protocol.session

/** One word or phrase a content filter looks for. */
public data class FilterKeyword(
    /** The server's id for the keyword, or null for one not saved yet. */
    val id: String?,
    /** The word or phrase. */
    val keyword: String,
    /** Whether it must appear as a whole word. */
    val isWholeWord: Boolean,
)
