package zone.thewired.droid.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Asks whether to sign [account] out; [onConfirm] signs it out, [onDismiss] keeps it. */
@Composable
internal fun AccountSignOutDialog(
    account: StoredAccount,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = stringResource(R.string.accounts_sign_out), onClick = onConfirm) },
        modifier = modifier,
        dismissButton = { BracketButton(label = stringResource(R.string.accounts_cancel), onClick = onDismiss) },
        title = { PromptHeader(title = stringResource(R.string.accounts_sign_out_title)) },
        text = {
            Text(
                text = stringResource(R.string.accounts_sign_out_body, account.handle.toString()),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
    )
}
