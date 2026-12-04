package zone.thewired.droid.feature.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredFonts
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space around the field. */
private val FIELD_PADDING = 12.dp

/** The glyph in front of what is typed, like a shell prompt. */
private const val PROMPT_GLYPH = "> "

/**
 * The field the query is typed into: monospace, with a prompt glyph in front. The search starts by
 * itself while typing; the keyboard's search key runs the query at once, through [onSearch], and puts
 * the keyboard away.
 */
@Composable
internal fun SearchField(
    query: TextFieldState,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        state = query,
        modifier = modifier.fillMaxWidth().padding(FIELD_PADDING),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = WiredFonts.mono),
        leadingIcon = { Text(text = PROMPT_GLYPH, color = WiredTheme.colors.accent) },
        placeholder = { Text(text = stringResource(R.string.search_hint)) },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = {
            focus.clearFocus()
            onSearch()
        },
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = WiredTheme.colors.foreground,
                unfocusedTextColor = WiredTheme.colors.foreground,
                focusedBorderColor = WiredTheme.colors.borderFocus,
                unfocusedBorderColor = WiredTheme.colors.borderIdle,
                focusedPlaceholderColor = WiredTheme.colors.dim,
                unfocusedPlaceholderColor = WiredTheme.colors.dim,
                cursorColor = WiredTheme.colors.accent,
            ),
    )
}
