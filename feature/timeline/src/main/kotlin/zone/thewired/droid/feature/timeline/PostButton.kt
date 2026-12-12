package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * The floating pencil: a tap opens the composer; where [isScrobbleAvailable], a long press opens a menu of
 * other ways to post, for now only a scrobble.
 */
@Composable
internal fun PostButton(
    isScrobbleAvailable: Boolean,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val openMenu: () -> Unit = { isMenuOpen = true }
    val menuLabel = stringResource(R.string.timeline_more_ways)
    Box(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.Compose,
            label = stringResource(R.string.timeline_compose),
            onClick = actions.onCompose,
            modifier =
                Modifier
                    .background(WiredTheme.colors.barBackground)
                    .border(FLOATING_BORDER, WiredTheme.colors.borderFocus),
            onLongClick = openMenu.takeIf { isScrobbleAvailable },
            longClickLabel = menuLabel.takeIf { isScrobbleAvailable },
        )
        if (isMenuOpen) OverlayPresence()
        WiredDropdownMenu(isExpanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = {
                    Text(text = stringResource(R.string.timeline_scrobble), style = MaterialTheme.typography.labelLarge)
                },
                leadingIcon = { Icon(painter = painterResource(Glyph.Scrobble.drawable), contentDescription = null) },
                onClick = {
                    isMenuOpen = false
                    actions.onScrobble()
                },
            )
        }
    }
}
