package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.text.input.TextFieldState

/** The text fields of the announcement editor, owned by its view model. */
public data class AnnouncementEditorFields(
    /** The text of the announcement. */
    val text: TextFieldState,
    /** The start time as typed. */
    val starts: TextFieldState,
    /** The end time as typed. */
    val ends: TextFieldState,
)
