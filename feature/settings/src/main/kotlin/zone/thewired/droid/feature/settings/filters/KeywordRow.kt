package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.text.input.TextFieldState

/**
 * One keyword being edited: the saved keyword's id, or null for a new one, its text and whether it matches whole
 * words only.
 */
public data class KeywordRow(
    /** The server's id for the keyword, or null when it is new. */
    val id: String? = null,
    /** The keyword as it is typed. */
    val text: TextFieldState = TextFieldState(),
    /** Whether it must match a whole word. */
    val isWholeWord: Boolean = true,
)
