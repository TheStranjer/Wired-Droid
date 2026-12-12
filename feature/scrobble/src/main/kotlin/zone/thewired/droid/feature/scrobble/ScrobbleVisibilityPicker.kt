package zone.thewired.droid.feature.scrobble

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Visibility

/** The short word that names this visibility on the picker and in its menu. */
@Composable
@ReadOnlyComposable
internal fun Visibility.label(): String =
    stringResource(
        when (this) {
            // A listen is never local-only; it reads as public, so every visibility has a name.
            Visibility.Public, Visibility.LocalOnly -> R.string.scrobble_visibility_public

            Visibility.Unlisted -> R.string.scrobble_visibility_unlisted

            Visibility.FollowersOnly -> R.string.scrobble_visibility_followers

            Visibility.Direct -> R.string.scrobble_visibility_direct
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
 * A button showing the chosen [visibility] that opens a menu of the visibilities a listen may have; picking
 * one calls [onSelect] and closes the menu.
 */
@Composable
internal fun ScrobbleVisibilityPicker(
    visibility: Visibility,
    onSelect: (Visibility) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        GlyphButton(glyph = visibility.glyph(), label = visibility.label(), onClick = { isOpen = true })
        WiredDropdownMenu(isExpanded = isOpen, onDismissRequest = { isOpen = false }) {
            SCROBBLE_VISIBILITIES.forEach { option ->
                val color = if (option == visibility) WiredTheme.colors.accent else WiredTheme.colors.foreground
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
