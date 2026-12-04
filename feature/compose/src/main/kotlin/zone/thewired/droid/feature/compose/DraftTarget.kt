package zone.thewired.droid.feature.compose

/** What a kept draft answers: the post it replies to or quotes, or neither for a new post. */
public data class DraftTarget(
    /** The id of the post the draft replies to, or null. */
    val replyToId: String?,
    /** The id of the post the draft quotes, or null. */
    val quoteId: String?,
)
