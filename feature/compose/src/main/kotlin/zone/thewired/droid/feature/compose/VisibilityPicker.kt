package zone.thewired.droid.feature.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility

/** The short word that names this visibility on the picker and in its menu. */
@Composable
@ReadOnlyComposable
internal fun Visibility.label(): String =
    stringResource(
        when (this) {
            Visibility.Public -> R.string.visibility_public
            Visibility.Unlisted -> R.string.visibility_unlisted
            Visibility.FollowersOnly -> R.string.visibility_followers
            Visibility.Direct -> R.string.visibility_direct
            Visibility.LocalOnly -> R.string.visibility_local
        },
    )

/** The glyph that stands for this visibility on the picker. */
internal fun Visibility.glyph(): Glyph =
    when (this) {
        Visibility.Public -> Glyph.VisibilityPublic
        Visibility.Unlisted -> Glyph.VisibilityUnlisted
        Visibility.FollowersOnly -> Glyph.VisibilityPrivate
        Visibility.Direct -> Glyph.VisibilityDirect
        Visibility.LocalOnly -> Glyph.Home
    }

/**
 * A button showing the chosen visibility of [state], with its name beside it, that opens a menu of the
 * visibilities the server offers; picking one calls [onSelect] and closes the menu.
 */
@Composable
internal fun VisibilityPicker(
    state: ComposeUiState,
    onSelect: (Visibility) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphButton(glyph = state.visibility.glyph(), label = state.visibility.label(), onClick = { isOpen = true })
            // The button already says the name, so the screen reader must not read it twice.
            Text(
                text = state.visibility.label(),
                modifier = Modifier.clearAndSetSemantics {},
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            state.availableVisibilities.forEach { option ->
                val color = if (option == state.visibility) WiredTheme.colors.accent else WiredTheme.colors.foreground
                DropdownMenuItem(
                    text = { Text(text = option.label(), color = color, style = MaterialTheme.typography.labelLarge) },
                    onClick = {
                        isOpen = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
