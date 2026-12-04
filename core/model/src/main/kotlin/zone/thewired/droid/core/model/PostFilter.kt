package zone.thewired.droid.core.model

/** A content filter of the reader's that matched a post. */
public data class PostFilter(
    /** The server's id for the filter. */
    val id: String,
    /** The filter's title, shown in place of a collapsed post. */
    val title: String,
    /** What the filter does to a matching post. */
    val action: FilterAction,
    /** Where the filter applies; a post is filtered only in these contexts. */
    val contexts: Set<FilterContext>,
)
