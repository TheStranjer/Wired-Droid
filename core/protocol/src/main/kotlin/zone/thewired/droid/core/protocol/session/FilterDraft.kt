package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext

/** A content filter as the reader wrote it, to create or to replace an existing one. */
public data class FilterDraft(
    /** The title. */
    val title: String,
    /** Where it applies; never empty. */
    val contexts: Set<FilterContext>,
    /** What it does to a matching post. */
    val action: FilterAction,
    /** The keywords to keep or add: one with an id changes that keyword, one without adds a keyword. */
    val keywords: List<FilterKeyword>,
    /** The ids of the existing keywords to remove; empty when creating. */
    val removedKeywordIds: List<String> = emptyList(),
    /** How long from now it applies, in seconds, or null for always. */
    val expiresInSeconds: Long? = null,
)
