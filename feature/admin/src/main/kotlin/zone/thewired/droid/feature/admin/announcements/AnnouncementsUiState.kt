package zone.thewired.droid.feature.admin.announcements

import zone.thewired.droid.core.protocol.session.SessionError

/** What the announcements screen shows besides the list. */
public data class AnnouncementsUiState(
    /** Whether a delete is on its way. */
    val isBusy: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
