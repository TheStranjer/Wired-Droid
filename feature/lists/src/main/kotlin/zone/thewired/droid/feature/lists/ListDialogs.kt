package zone.thewired.droid.feature.lists

import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.session.TimelineList

/**
 * The dialogs of the lists screen: one that renames [renaming] and one that asks before [deleting] goes, each only
 * when its list is given. [onClose] closes whichever is open.
 */
@Composable
internal fun ListDialogs(
    renaming: TimelineList?,
    deleting: TimelineList?,
    actions: ListsActions,
    onClose: () -> Unit,
) {
    renaming?.let { list ->
        RenameDialog(
            list = list,
            onRename = { title ->
                actions.onRename(list.id, title)
                onClose()
            },
            onDismiss = onClose,
        )
    }
    deleting?.let { list ->
        DeleteDialog(
            onConfirm = {
                actions.onDelete(list.id)
                onClose()
            },
            onDismiss = onClose,
        )
    }
}

/** Asks for a new title for [list], starting from the one it has. */
@Composable
private fun RenameDialog(
    list: TimelineList,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val title = rememberTextFieldState(list.title)
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.lists_rename_save),
                onClick = { onRename(title.text.toString()) },
            )
        },
        dismissButton = { BracketButton(label = stringResource(R.string.lists_cancel), onClick = onDismiss) },
        title = { PromptHeader(title = stringResource(R.string.lists_rename_title)) },
        text = {
            OutlinedTextField(
                state = title,
                label = { Text(stringResource(R.string.lists_new_title)) },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        },
    )
}

/** Asks whether to delete a list; [onConfirm] deletes it, [onDismiss] keeps it. */
@Composable
private fun DeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = stringResource(R.string.lists_delete), onClick = onConfirm) },
        dismissButton = { BracketButton(label = stringResource(R.string.lists_keep), onClick = onDismiss) },
        title = { PromptHeader(title = stringResource(R.string.lists_delete_title)) },
        text = {
            Text(
                text = stringResource(R.string.lists_delete_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
    )
}
