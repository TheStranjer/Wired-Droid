package zone.thewired.droid.core.ui.media

import android.content.ClipData
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.ui.R

/**
 * The menu of what the reader can do with [media]'s full-size file, shown while [isOpen]: save it, share it,
 * copy its link, or open it in the browser. Every choice closes the menu through [onDismiss] first; saving and
 * sharing then go to [onSave] and [onShare], which the caller carries out. The menu anchors to where it is placed.
 */
@Composable
public fun MediaMenu(
    media: MediaAttachment,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(R.string.media_menu_link_copied)
    if (isOpen) OverlayPresence()
    WiredDropdownMenu(isExpanded = isOpen, onDismissRequest = onDismiss, modifier = modifier) {
        MediaMenuEntry(
            label = stringResource(R.string.media_menu_save),
            onClick = {
                onDismiss()
                onSave()
            },
        )
        MediaMenuEntry(
            label = stringResource(R.string.media_menu_share),
            onClick = {
                onDismiss()
                onShare()
            },
        )
        MediaMenuEntry(
            label = stringResource(R.string.media_menu_copy_link),
            onClick = {
                onDismiss()
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(copied, media.url))) }
            },
        )
        MediaMenuEntry(
            label = stringResource(R.string.media_menu_open),
            onClick = {
                onDismiss()
                try {
                    uriHandler.openUri(media.url)
                } catch (ignored: IllegalArgumentException) {
                    // No app can open the address; there is nothing more to do.
                }
            },
        )
    }
}

/** One line of the media menu: [label], and a tap runs [onClick]. */
@Composable
private fun MediaMenuEntry(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = WiredTheme.colors.foreground,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}
