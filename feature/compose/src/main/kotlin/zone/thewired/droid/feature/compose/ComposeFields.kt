package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState

/** The composer's editable fields, owned by the view model. */
internal data class ComposeFields(
    /** The post's text. */
    val text: TextFieldState,
    /** The content warning. */
    val spoiler: TextFieldState,
)
