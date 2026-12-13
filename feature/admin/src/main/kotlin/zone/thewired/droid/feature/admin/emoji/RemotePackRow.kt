package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminEmojiPack
import zone.thewired.droid.feature.admin.R

/** The space beside the download button, which lines its label up with the row above. */
private val BUTTON_SIDE_PADDING = 12.dp

/** The space beside the note that a pack cannot be downloaded. */
private val NOTE_SIDE_PADDING = 16.dp

/** A pack another server shares: shown as [PackRow] shows it, with a download button that asks for a name. */
@Composable
internal fun RemotePackRow(
    pack: AdminEmojiPack,
    isBusy: Boolean,
    onDownload: (AdminEmojiPack, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        PackRow(pack = pack, onOpen = { isAsking = true })
        if (pack.metadata.isDownloadable) {
            BracketButton(
                label = stringResource(R.string.admin_emoji_download),
                onClick = { isAsking = true },
                modifier = Modifier.padding(horizontal = BUTTON_SIDE_PADDING),
                enabled = !isBusy,
            )
        } else {
            Text(
                text = stringResource(R.string.admin_emoji_not_downloadable),
                modifier = Modifier.padding(horizontal = NOTE_SIDE_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (isAsking && pack.metadata.isDownloadable) {
            DownloadDialog(
                packName = pack.name,
                isBusy = isBusy,
                onDownload = { saveAs ->
                    onDownload(pack, saveAs)
                    isAsking = false
                },
                onDismiss = { isAsking = false },
            )
        }
    }
}

/**
 * Asks what to save the pack [packName] as; the field starts with its own name. [onDownload] gets what was typed
 * and waits while [isBusy]; [onDismiss] drops the question.
 */
@Composable
private fun DownloadDialog(
    packName: String,
    isBusy: Boolean,
    onDownload: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = rememberTextFieldState(packName)
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.admin_emoji_download),
                onClick = { onDownload(field.text.toString()) },
                enabled = !isBusy,
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_emoji_download_title, packName)) },
        text = {
            OutlinedTextField(
                state = field,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.admin_emoji_save_as)) },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        },
    )
}
