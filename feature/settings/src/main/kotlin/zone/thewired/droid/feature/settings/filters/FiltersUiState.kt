package zone.thewired.droid.feature.settings.filters

import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.protocol.session.SessionError

/** What the filter list shows. */
public data class FiltersUiState(
    /** Whether the filters are still being loaded. */
    val isLoading: Boolean = true,
    /** The account's filters, in the server's order. */
    val filters: List<ContentFilter> = emptyList(),
    /** Why the last load or delete failed, or null when it did not. */
    val error: SessionError? = null,
    /**
     * Whether the server groups keywords under a title and applies warnings; false on servers with one phrase
     * per filter.
     */
    val hasFilterGroups: Boolean = true,
)
