package zone.thewired.droid.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Relationship

/** The space around the sentence that opens the relationship menu. */
private val SENTENCE_PADDING_HORIZONTAL = 12.dp

/** The space above and below the sentence that opens the relationship menu. */
private val SENTENCE_PADDING_VERTICAL = 8.dp

/**
 * The line `relationship (?): [glyph]` of another account's profile: one glyph for how the reader and the
 * account of [relationship] stand. A tap on the glyph opens a menu that says the standing in words and
 * offers to follow, unfollow or take back a request, and to block or unblock; unfollowing and blocking ask
 * first, naming the account by its [handle]. A tap on `(?)` opens the legend of the glyphs. The glyph is disabled while [isBusy].
 */
@Composable
internal fun ProfileRelationship(
    relationship: Relationship,
    handle: String,
    isBusy: Boolean,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    val standing = relationship.standing()
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isLegendOpen by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf<RelationshipChoice?>(null) }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        DimWord(text = stringResource(R.string.profile_relationship_label))
        HelpButton(onClick = { isLegendOpen = true })
        DimWord(text = stringResource(R.string.profile_relationship_separator))
        Box {
            GlyphButton(
                glyph = standing.glyph,
                label = stringResource(standing.sentence),
                onClick = { isMenuOpen = true },
                isActive = standing.isLit,
                enabled = !isBusy,
                tint = standing.tint(),
            )
            RelationshipMenu(
                standing = standing,
                isOpen = isMenuOpen,
                onDismiss = { isMenuOpen = false },
                onChoose = { it.perform(actions = actions, ask = { choice -> confirming = choice }) },
            )
        }
    }
    if (isLegendOpen) RelationshipLegend(onDismiss = { isLegendOpen = false })
    if (confirming == RelationshipChoice.Unfollow) {
        UnfollowDialog(
            handle = handle,
            onConfirm = {
                confirming = null
                actions.onToggleFollow()
            },
            onDismiss = { confirming = null },
        )
    }
    if (confirming == RelationshipChoice.Block) {
        BlockDialog(
            handle = handle,
            onConfirm = {
                confirming = null
                actions.onToggleBlock()
            },
            onDismiss = { confirming = null },
        )
    }
}

/** A few dim words of the relationship line. */
@Composable
private fun DimWord(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The `(?)` that [onClick] answers by showing what the glyphs mean. */
@Composable
private fun HelpButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.profile_relationship_help_description)
    Text(
        text = stringResource(R.string.profile_relationship_help),
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** What a line of the relationship menu does when it is chosen. */
private enum class RelationshipChoice {
    /** Follows the account, or takes a waiting request back. */
    Follow,

    /** Stops following the account, after asking. */
    Unfollow,

    /** Blocks the account, after asking. */
    Block,

    /** Unblocks the account at once. */
    Unblock,
    ;

    /** Does what this choice means with [actions]; [ask] is told of the choices that ask first. */
    fun perform(
        actions: ProfileActions,
        ask: (RelationshipChoice) -> Unit,
    ) {
        when (this) {
            Follow -> actions.onToggleFollow()
            Unblock -> actions.onToggleBlock()
            Unfollow, Block -> ask(this)
        }
    }
}

/**
 * The menu of the relationship glyph, open while [isOpen]: first the [standing] in words, then, unless a
 * block is in the way, the line that follows, unfollows or takes a request back, and always the line that
 * blocks or, while the reader blocks the account, unblocks. [onDismiss] closes it; a chosen line closes it
 * first and is then handed to [onChoose].
 */
@Composable
private fun RelationshipMenu(
    standing: RelationshipStanding,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onChoose: (RelationshipChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val choose: (RelationshipChoice) -> Unit = { choice ->
        onDismiss()
        onChoose(choice)
    }
    WiredDropdownMenu(
        isExpanded = isOpen,
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = WiredTheme.colors.barBackground,
    ) {
        Text(
            text = stringResource(standing.sentence),
            modifier = Modifier.padding(horizontal = SENTENCE_PADDING_HORIZONTAL, vertical = SENTENCE_PADDING_VERTICAL),
            color = if (standing.isBlock) WiredTheme.colors.error else WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelLarge,
        )
        FollowEntry(standing = standing, onChoose = choose)
        BlockEntry(standing = standing, onChoose = choose)
    }
}

/** The menu line that follows, unfollows or takes back a request as [standing] says; none under a block. */
@Composable
private fun FollowEntry(
    standing: RelationshipStanding,
    onChoose: (RelationshipChoice) -> Unit,
) {
    if (standing.isBlock) return
    val isFollowing = standing == RelationshipStanding.Following || standing == RelationshipStanding.Mutual
    val label =
        when {
            isFollowing -> R.string.profile_unfollow
            standing == RelationshipStanding.Requested -> R.string.profile_cancel_request
            else -> R.string.profile_follow
        }
    ProfileMenuEntry(
        label = stringResource(label),
        onClick = { onChoose(if (isFollowing) RelationshipChoice.Unfollow else RelationshipChoice.Follow) },
    )
}

/** The menu line that blocks, or unblocks while the reader blocks the account. */
@Composable
private fun BlockEntry(
    standing: RelationshipStanding,
    onChoose: (RelationshipChoice) -> Unit,
) {
    val isUnblocking = standing == RelationshipStanding.Blocking || standing == RelationshipStanding.MutualBlock
    ProfileMenuEntry(
        label = stringResource(if (isUnblocking) R.string.profile_unblock else R.string.profile_block),
        onClick = { onChoose(if (isUnblocking) RelationshipChoice.Unblock else RelationshipChoice.Block) },
    )
}

/** Asks whether to stop following [handle]; [onConfirm] unfollows, [onDismiss] keeps following. */
@Composable
private fun UnfollowDialog(
    handle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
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

/** Asks whether to block [handle]; [onConfirm] blocks, [onDismiss] leaves things as they are. */
@Composable
private fun BlockDialog(
    handle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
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
