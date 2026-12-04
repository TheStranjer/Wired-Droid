package zone.thewired.droid.feature.settings.filters

import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Instant

/** What the filter editor shows besides its text fields. */
public data class FilterEditorUiState(
    /** Whether an existing filter is still being loaded; false for a new one. */
    val isLoading: Boolean = false,
    /** Whether the filter is being saved. */
    val isSaving: Boolean = false,
    /** Why the last load or save failed, or null when it did not. */
    val error: SessionError? = null,
    /** What keeps the filter from being saved, or null. */
    val problem: FilterProblem? = null,
    /** Where the filter applies. */
    val contexts: Set<FilterContext> = DEFAULT_CONTEXTS,
    /** What it does to a matching post. */
    val action: FilterAction = FilterAction.Warn,
    /** How long it applies once saved. */
    val expiry: FilterExpiry = FilterExpiry.Never,
    /**
     * When the existing filter expires, or null when it never does or the filter is new; [FilterExpiry.Kept]
     * keeps it.
     */
    val expiresAt: Instant? = null,
    /**
     * Whether filters have titles, several keywords, warnings and the account context; false on servers with one
     * phrase per filter.
     */
    val hasFilterGroups: Boolean = true,
)

/** Where a new filter applies until the reader changes it: everywhere but profiles. */
internal val DEFAULT_CONTEXTS: Set<FilterContext> =
    setOf(FilterContext.Home, FilterContext.Notifications, FilterContext.Public, FilterContext.Thread)
