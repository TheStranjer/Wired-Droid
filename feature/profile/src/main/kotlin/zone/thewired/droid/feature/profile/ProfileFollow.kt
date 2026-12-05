package zone.thewired.droid.feature.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship

/** The gap between the button and the badge. */
private val FOLLOW_GAP = 8.dp

/** The string that names what the follow button does now. */
@StringRes
private fun Relationship.buttonLabel(): Int =
    when {
        isFollowing -> R.string.profile_unfollow
        isRequested -> R.string.profile_requested
        else -> R.string.profile_follow
    }

/**
 * The button that follows the account, unfollows it or, while a request waits, takes the request back,
 * disabled while [isBusy], and a badge when the account follows the reader. Unfollowing asks first,
 * naming the account by its [handle].
 */
@Composable
internal fun ProfileFollow(
    relationship: Relationship,
    handle: String,
    isBusy: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isConfirming by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(FOLLOW_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BracketButton(
            label = stringResource(relationship.buttonLabel()),
            onClick = { if (relationship.isFollowing) isConfirming = true else onToggle() },
            isActive = relationship.isFollowing,
            enabled = !isBusy,
        )
        if (relationship.isFollowedBy) {
            Text(
                text = stringResource(R.string.profile_follows_you),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
    if (isConfirming) {
        UnfollowDialog(
            handle = handle,
            onConfirm = {
                isConfirming = false
                onToggle()
            },
            onDismiss = { isConfirming = false },
        )
    }
}

/** Asks whether to stop following [handle]; [onConfirm] unfollows, [onDismiss] keeps following. */
@Composable
private fun UnfollowDialog(
    handle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = stringResource(R.string.profile_unfollow), onClick = onConfirm) },
        modifier = modifier,
        dismissButton = { BracketButton(label = stringResource(R.string.profile_cancel), onClick = onDismiss) },
        title = { PromptHeader(title = stringResource(R.string.profile_unfollow_title, handle)) },
        text = {
            Text(
                text = stringResource(R.string.profile_unfollow_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
