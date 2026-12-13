package zone.thewired.droid.feature.admin.announcements

import zone.thewired.droid.core.protocol.session.SessionError

/** What the announcement editor shows besides its fields. */
public data class AnnouncementEditorUiState(
    /** Whether the announcement is being loaded; false for a new one. */
    val isLoading: Boolean = false,
    /** Whether a save is on its way. */
    val isBusy: Boolean = false,
    /** The all-day switch. */
    val isAllDay: Boolean = false,
    /** Whether it was saved; the screen then closes. */
    val isSaved: Boolean = false,
    /** What the editor found wrong, until the next save or dismiss. */
    val problem: AnnouncementProblem? = null,
    /** What went wrong on the server last, until dismissed. */
    val error: SessionError? = null,
)
