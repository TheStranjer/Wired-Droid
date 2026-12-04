package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import kotlin.time.Instant

/** One of the reader's content filters, as the server keeps it. */
public data class ContentFilter(
    /** The server's id for the filter. */
    val id: String,
    /** The filter's title, shown in place of a post it collapses. */
    val title: String,
    /** Where the filter applies. */
    val contexts: Set<FilterContext>,
    /** What the filter does to a matching post. */
    val action: FilterAction,
    /** What the filter looks for. */
    val keywords: List<FilterKeyword>,
    /** When the filter stops applying, or null when it never does. */
    val expiresAt: Instant?,
)
