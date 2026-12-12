package zone.thewired.droid.core.ui.post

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
import zone.thewired.droid.core.ui.R

/**
 * Asks before something is done to a post: [title] and [body] say what, the [confirmLabel] button runs
 * [onConfirm], and cancelling, going back or tapping outside runs [onDismiss].
 */
@Composable
internal fun PostConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = confirmLabel, onClick = onConfirm) },
        modifier = modifier,
        dismissButton = { BracketButton(label = stringResource(R.string.post_cancel), onClick = onDismiss) },
        title = { PromptHeader(title = title) },
        text = {
            Text(
                text = body,
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
