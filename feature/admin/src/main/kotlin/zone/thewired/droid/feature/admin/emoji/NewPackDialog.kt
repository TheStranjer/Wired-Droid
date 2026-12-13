package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.feature.admin.R

/** Asks for the name of a new pack in [name]; [onCreate] makes it, [onDismiss] drops the question. */
@Composable
internal fun NewPackDialog(
    name: TextFieldState,
    isBusy: Boolean,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.admin_emoji_create),
                onClick = onCreate,
                enabled = !isBusy && name.text.isNotBlank(),
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_emoji_new_pack_title)) },
        text = {
            OutlinedTextField(
                state = name,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.admin_emoji_pack_name)) },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        },
    )
}
