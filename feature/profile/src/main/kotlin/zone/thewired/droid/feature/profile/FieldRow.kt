package zone.thewired.droid.feature.profile

import androidx.compose.foundation.text.input.TextFieldState

/** One profile field being edited: its label and its content. */
public data class FieldRow(
    /** The field's label. */
    public val name: TextFieldState = TextFieldState(),
    /** The field's content. */
    public val value: TextFieldState = TextFieldState(),
)
