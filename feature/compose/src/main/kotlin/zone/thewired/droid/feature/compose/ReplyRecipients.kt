package zone.thewired.droid.feature.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Handle

/** The least height of each tappable line, so it is an accessible touch target. */
private val MIN_TOUCH_HEIGHT = 48.dp

/** The space between a recipient's box and handle. */
private val ROW_SPACING = 8.dp

/**
 * The line that says who a reply goes to, for a reply addressed outside its text. Tapping it opens the
 * reply's possible recipients, where [onToggle] drops one or adds it back.
 */
@Composable
internal fun ReplyRecipients(
    state: ComposeUiState,
    onToggle: (Handle) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val summary =
        if (state.addressed.isEmpty()) {
            stringResource(R.string.compose_replying_to_post)
        } else {
            stringResource(R.string.compose_replying_to, state.addressed.joinToString(separator = " "))
        }
    Box(modifier = modifier.fillMaxWidth()) {
        Text(
            text = summary,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = MIN_TOUCH_HEIGHT)
                    .clickable(onClickLabel = stringResource(R.string.compose_recipients_edit)) { isEditing = true }
                    .wrapContentHeight(align = Alignment.CenterVertically),
            style = MaterialTheme.typography.labelLarge,
            color = WiredTheme.colors.accent,
        )
        if (isEditing) {
            RecipientsDialog(state = state, onToggle = onToggle, onDismiss = { isEditing = false })
        }
    }
}

/** The reply's possible recipients, each with a box that is ticked while the reply goes to them. */
@Composable
private fun RecipientsDialog(
    state: ComposeUiState,
    onToggle: (Handle) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.compose_recipients_done)) }
        },
        modifier = modifier,
        title = { Text(text = stringResource(R.string.compose_recipients_title)) },
        text = {
            Column {
                state.replyRecipients.forEach { handle ->
                    RecipientRow(handle = handle, isChecked = handle in state.addressed, onToggle = onToggle)
                }
            }
        },
    )
}

/** One possible recipient, [handle], whose whole row ticks or unticks it, at least 48dp tall. */
@Composable
private fun RecipientRow(
    handle: Handle,
    isChecked: Boolean,
    onToggle: (Handle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = MIN_TOUCH_HEIGHT)
                .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = { onToggle(handle) }),
        horizontalArrangement = Arrangement.spacedBy(ROW_SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null)
        Text(
            text = handle.toString(),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
