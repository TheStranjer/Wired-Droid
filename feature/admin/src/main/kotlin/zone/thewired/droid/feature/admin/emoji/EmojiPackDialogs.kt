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
import zone.thewired.droid.feature.admin.R

/** The space around the delete pack button. */
private val DELETE_PADDING = 12.dp

/** The button that deletes the pack [packName] after asking; it waits while [isBusy]. */
@Composable
internal fun DeletePackButton(
    packName: String,
    isBusy: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.padding(DELETE_PADDING)) {
        BracketButton(
            label = stringResource(R.string.admin_emoji_delete_pack),
            onClick = { isAsking = true },
            enabled = !isBusy,
        )
        if (isAsking) {
            QuestionDialog(
                title = stringResource(R.string.admin_emoji_delete_pack_title, packName),
                body = stringResource(R.string.admin_emoji_delete_pack_body),
                confirmLabel = stringResource(R.string.admin_emoji_delete_pack),
                onConfirm = {
                    onDelete()
                    isAsking = false
                },
                onDismiss = { isAsking = false },
            )
        }
    }
}

/** Asks before the emoji [shortcode] is deleted: confirming runs [onConfirm]; anything else runs [onDismiss]. */
@Composable
internal fun DeleteEmojiDialog(
    shortcode: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    QuestionDialog(
        title = stringResource(R.string.admin_emoji_delete_title, shortcode),
        body = stringResource(R.string.admin_emoji_delete_body),
        confirmLabel = stringResource(R.string.admin_emoji_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

/**
 * Asks for the new shortcode of the emoji [shortcode], which the field starts with. [onRename] gets what was typed
 * once it is a valid shortcode; [onDismiss] drops the question.
 */
@Composable
internal fun RenameEmojiDialog(
    shortcode: String,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = rememberTextFieldState(shortcode)
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.admin_emoji_rename),
                onClick = { onRename(field.text.toString()) },
                enabled = isValidShortcode(field.text.toString().trim()),
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_emoji_rename_title, shortcode)) },
        text = {
            OutlinedTextField(
                state = field,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.admin_emoji_new_shortcode)) },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        },
    )
}

/** A yes-or-no question before something is deleted. */
@Composable
private fun QuestionDialog(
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
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = title) },
        text = {
            Text(text = body, color = WiredTheme.colors.foreground, style = MaterialTheme.typography.bodyMedium)
        },
    )
}
