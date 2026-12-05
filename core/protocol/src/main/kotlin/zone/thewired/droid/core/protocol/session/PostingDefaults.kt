package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.Visibility

/** How the account's new posts start: who they reach, and whether their media is marked sensitive. */
public data class PostingDefaults(
    /** Who a new post reaches unless the owner picks otherwise. */
    val visibility: Visibility,
    /** Whether a new post's media starts marked sensitive. */
    val isSensitive: Boolean,
)
