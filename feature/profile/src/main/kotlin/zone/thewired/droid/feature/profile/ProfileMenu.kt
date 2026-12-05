package zone.thewired.droid.feature.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship

/**
 * The `more` button of another account's profile and its menu: mute or unmute, block or unblock, as
 * [relationship] stands. Blocking asks first, naming the account by its [handle]; the rest take one tap.
 * Disabled while [isBusy].
 */
@Composable
internal fun ProfileMenu(
    relationship: Relationship,
    handle: String,
    isBusy: Boolean,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var isConfirmingBlock by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.More,
            label = stringResource(R.string.profile_more),
            onClick = { isOpen = true },
            enabled = !isBusy,
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = WiredTheme.colors.barBackground,
        ) {
            ProfileMenuEntry(
                label = stringResource(if (relationship.isMuting) R.string.profile_unmute else R.string.profile_mute),
                onClick = {
                    isOpen = false
                    actions.onToggleMute()
                },
            )
            ProfileMenuEntry(
                label =
                    stringResource(if (relationship.isBlocking) R.string.profile_unblock else R.string.profile_block),
                onClick = {
                    isOpen = false
                    if (relationship.isBlocking) actions.onToggleBlock() else isConfirmingBlock = true
                },
            )
        }
        if (isConfirmingBlock) {
            BlockDialog(
                handle = handle,
                onConfirm = {
                    isConfirmingBlock = false
                    actions.onToggleBlock()
                },
                onDismiss = { isConfirmingBlock = false },
            )
        }
    }
}

/** The menu's line that reads [label]; a tap runs [onClick]. */
@Composable
private fun ProfileMenuEntry(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = WiredTheme.colors.foreground,
            )
        },
        onClick = onClick,
        modifier = modifier,
    )
}

/** Asks whether to block [handle]; [onConfirm] blocks, [onDismiss] leaves things as they are. */
@Composable
private fun BlockDialog(
    handle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = stringResource(R.string.profile_block), onClick = onConfirm) },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.profile_block_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.profile_block_title, handle)) },
        text = {
            Text(
                text = stringResource(R.string.profile_block_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
