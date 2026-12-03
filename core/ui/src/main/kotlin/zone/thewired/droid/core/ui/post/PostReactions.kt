package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.CustomEmoji
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction
import zone.thewired.droid.core.model.spokenName
import zone.thewired.droid.core.ui.R
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The corner radius of a chip. */
private val CHIP_CORNER = 4.dp

/** The width of a chip's border. */
private val CHIP_BORDER = 1.dp

/** The space around a chip's text. */
private val CHIP_PADDING = 4.dp

/** The gap between chips. */
private val CHIP_GAP = 4.dp

/**
 * The emoji reactions of [post] as a scrolling row of small chips; tapping one asks [onAction] to toggle it,
 * a long press asks who reacted.
 */
@Composable
internal fun PostReactions(
    post: Post,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
    ) {
        post.reactions.forEach { ReactionChip(reaction = it, onAction = onAction) }
    }
}

/**
 * One chip, `emoji count`, with an accent border when the signed-in account reacted.
 *
 * The outer row is the touch target: at least 48dp, one screen-reader node, the click and long-click actions
 * inside it.
 */
@Composable
private fun ReactionChip(
    reaction: Reaction,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (reaction.isMine) WiredTheme.colors.accent else WiredTheme.colors.borderIdle
    val description = stringResource(R.string.post_reaction, reaction.spokenName, reaction.count)
    val toggle = { onAction(PostAction.ToggleReaction(emoji = reaction.emoji, url = reaction.url)) }
    val whoLabel = stringResource(R.string.post_reacted_by)
    Row(
        modifier =
            modifier
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = null,
                    onLongClickLabel = whoLabel,
                    onLongClick = { onAction(PostAction.OpenEngagement(kind = EngagementKind.Reactions)) },
                    onClick = toggle,
                )
                // After the click modifier, so the click and long-click actions are kept.
                .chipSemantics(description = description, isSelected = reaction.isMine)
                .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .border(width = CHIP_BORDER, color = color, shape = RoundedCornerShape(CHIP_CORNER))
                    .padding(CHIP_PADDING),
        ) {
            ReactionLabel(reaction = reaction)
        }
    }
}

/** The text of a chip: a Unicode emoji as text, a custom emoji as its image, then the count. */
@Composable
private fun ReactionLabel(
    reaction: Reaction,
    modifier: Modifier = Modifier,
) {
    val url = reaction.url
    if (url == null) {
        Text(
            text = "${reaction.emoji} ${reaction.count}",
            modifier = modifier,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.labelMedium,
        )
    } else {
        val emojis =
            remember(key1 = reaction.emoji, key2 = url) {
                EmojiSet(listOf(CustomEmoji(shortcode = reaction.emoji, url = url)))
            }
        EmojiText(
            text = ":${reaction.emoji}: ${reaction.count}",
            emojis = emojis,
            modifier = modifier,
            style = MaterialTheme.typography.labelMedium,
            color = WiredTheme.colors.foreground,
        )
    }
}

/** Gives the chip one screen-reader node that says [description] and whether it is [isSelected]. */
private fun Modifier.chipSemantics(
    description: String,
    isSelected: Boolean,
): Modifier =
    clearAndSetSemantics {
        contentDescription = description
        selected = isSelected
        role = Role.Button
    }
