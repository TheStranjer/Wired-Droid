package zone.thewired.droid.feature.admin.relays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.feature.admin.R

/** The space at the sides of a row. */
private val ROW_SIDE_PADDING = 16.dp

/** The smallest a row or the force box is, so it is always big enough to tap. */
private val MIN_ROW_HEIGHT = 48.dp

/** One relay: its address, whether it accepted, and an unfollow button that asks first and offers to force it. */
@Composable
internal fun RelayRow(
    relay: AdminRelay,
    isBusy: Boolean,
    onUnfollow: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    var isForced by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = MIN_ROW_HEIGHT).padding(horizontal = ROW_SIDE_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RelayDetails(relay = relay, modifier = Modifier.weight(1f))
        BracketButton(
            label = stringResource(R.string.admin_relay_unfollow),
            onClick = {
                isForced = false
                isAsking = true
            },
            enabled = !isBusy,
        )
    }
    if (isAsking) {
        UnfollowDialog(
            actor = relay.actor,
            isForced = isForced,
            onForceChange = { isForced = it },
            onConfirm = {
                onUnfollow(isForced)
                isAsking = false
            },
            onDismiss = { isAsking = false },
        )
    }
}

/** The address of [relay] and whether it accepted the follow. */
@Composable
private fun RelayDetails(
    relay: AdminRelay,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = relay.actor,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text =
                stringResource(
                    if (relay.isFollowedBack) R.string.admin_relay_accepted else R.string.admin_relay_pending,
                ),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * Asks whether to unfollow the relay [actor], with a box to force it: confirming runs [onConfirm]; anything else
 * runs [onDismiss].
 */
@Composable
private fun UnfollowDialog(
    actor: String,
    isForced: Boolean,
    onForceChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(label = stringResource(R.string.admin_relay_unfollow), onClick = onConfirm)
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_relay_unfollow_title, actor)) },
        text = { UnfollowQuestion(isForced = isForced, onForceChange = onForceChange) },
    )
}

/** What unfollowing does, and the box that forces it, ticked while [isForced]. */
@Composable
private fun UnfollowQuestion(
    isForced: Boolean,
    onForceChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.admin_relay_unfollow_body),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(
            modifier =
                Modifier
                    .toggleable(value = isForced, role = Role.Checkbox, onValueChange = onForceChange)
                    .heightIn(min = MIN_ROW_HEIGHT),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = isForced, onCheckedChange = null)
            Text(
                text = stringResource(R.string.admin_relay_force),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
