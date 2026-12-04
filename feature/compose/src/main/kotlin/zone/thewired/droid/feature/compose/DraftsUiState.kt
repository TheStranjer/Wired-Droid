package zone.thewired.droid.feature.compose

import zone.thewired.droid.core.datastore.StoredDraft

/** The list of an account's kept drafts. */
public data class DraftsUiState(
    /** The drafts, newest first. */
    val drafts: List<StoredDraft> = emptyList(),
    /** Whether the drafts are still being read. */
    val isLoading: Boolean = true,
    /** The handle of the account, shown in the header, or null until it is known. */
    val accountHandle: String? = null,
    /** The context of the draft the reader asked to delete, waiting for a yes, or null. */
    val pendingDelete: String? = null,
)
