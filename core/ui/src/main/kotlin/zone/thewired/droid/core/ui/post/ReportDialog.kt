package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.R

/** The longest comment servers take. */
private const val MAX_COMMENT = 1000

/** The most lines the comment field grows to before it scrolls. */
private const val COMMENT_LINES = 5

/** The space between the parts of the dialog, and between the forward label and its switch. */
private val SPACING = 8.dp

/**
 * Asks the reader why they report [post]'s author: an optional comment and whether to also tell the author's
 * server. [onSend] gets both; [onDismiss] reports nothing.
 */
@Composable
internal fun ReportDialog(
    post: Post,
    onSend: (comment: String, isForwarded: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val comment = rememberTextFieldState()
    var isForwarded by rememberSaveable { mutableStateOf(false) }
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.post_report_send),
                onClick = { onSend(comment.text.toString().trim(), isForwarded) },
            )
        },
        modifier = modifier,
        dismissButton = { BracketButton(label = stringResource(R.string.post_cancel), onClick = onDismiss) },
        title = { PromptHeader(title = stringResource(R.string.post_report_title, post.author.handle.toString())) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SPACING),
            ) {
                Text(
                    text = stringResource(R.string.post_report_body),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyMedium,
                )
                ReportCommentField(comment = comment)
                ReportForwardRow(
                    host = post.author.handle.host,
                    isForwarded = isForwarded,
                    onToggle = { isForwarded = it },
                )
            }
        },
    )
}

/** The field the reader writes [comment] in; it takes no more than [MAX_COMMENT] characters. */
@Composable
private fun ReportCommentField(
    comment: TextFieldState,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = comment,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = stringResource(R.string.post_report_comment)) },
        inputTransformation = InputTransformation.maxLengthReject(MAX_COMMENT),
        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = COMMENT_LINES),
        colors = reportFieldColors(),
    )
}

/**
 * The switch that also sends the report to the author's server [host]. The whole row is the touch target and
 * what screen readers hear; [onToggle] gets the new choice.
 */
@Composable
private fun ReportForwardRow(
    host: String,
    isForwarded: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .toggleable(value = isForwarded, role = Role.Switch, onValueChange = onToggle)
                .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.spacedBy(SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.post_report_forward, host),
            modifier = Modifier.weight(1f),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Switch(checked = isForwarded, onCheckedChange = null)
    }
}

/** The comment field's colours, the same as the app's other fields. */
@Composable
private fun reportFieldColors(): TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = WiredTheme.colors.foreground,
        unfocusedTextColor = WiredTheme.colors.foreground,
        focusedBorderColor = WiredTheme.colors.borderFocus,
        unfocusedBorderColor = WiredTheme.colors.borderIdle,
        focusedLabelColor = WiredTheme.colors.accent,
        unfocusedLabelColor = WiredTheme.colors.dim,
        cursorColor = WiredTheme.colors.accent,
    )
