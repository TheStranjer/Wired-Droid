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

/**
 * Says how the download or install in [status] is going. [onHide] puts it away, as do the system back and a tap
 * outside; the update carries on.
 */
@Composable
internal fun UpdateProgressDialog(
    status: UpdateStatus,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onHide,
        confirmButton = {
            BracketButton(label = stringResource(R.string.update_progress_hide), onClick = onHide)
        },
        modifier = modifier,
        title = { PromptHeader(title = stringResource(R.string.update_progress_title)) },
        text = {
            Text(
                text = updateStatusText(status),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
