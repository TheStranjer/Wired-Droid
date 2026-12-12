package zone.thewired.droid.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.update.UpdateStatus

/** Says why the release in [status] was not installed; [onClose] closes it, as do back and a tap outside. */
@Composable
internal fun UpdateFailedDialog(
    status: UpdateStatus.InstallFailed,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            BracketButton(label = stringResource(R.string.update_failed_close), onClick = onClose)
        },
        modifier = modifier,
        title = { PromptHeader(title = stringResource(R.string.update_failed_title)) },
        text = {
            Text(
                text = updateStatusText(status),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
