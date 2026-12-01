package zone.thewired.droid.feature.profile

import androidx.compose.foundation.text.input.TextFieldState

/** The form's editable text, owned by the view model. */
internal data class EditProfileFields(
    /** The display name as it is typed. */
    val displayName: TextFieldState,
    /** The bio as it is typed. */
    val note: TextFieldState,
    /** The profile field rows as they are typed. */
    val rows: List<FieldRow>,
)
