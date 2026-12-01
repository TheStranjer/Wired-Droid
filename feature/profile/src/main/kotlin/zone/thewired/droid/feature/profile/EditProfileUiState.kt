package zone.thewired.droid.feature.profile

import zone.thewired.droid.core.protocol.session.SessionError

/** The most profile fields the editor lets someone add. */
internal const val MAX_FIELDS: Int = 4

/** What the edit-profile screen shows besides its text fields. */
public data class EditProfileUiState(
    /** Whether the profile is still being loaded. */
    val isLoading: Boolean = true,
    /** Whether the edited profile is being saved. */
    val isSaving: Boolean = false,
    /** Why the last load or save failed, or null when it did not. */
    val error: SessionError? = null,
    /** Whether another field row may be added. */
    val hasRoomForField: Boolean = true,
)
