package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Reaction

/** The corner radius of a chip. */
private val CHIP_CORNER = 4.dp

/** The width of a chip's border. */
private val CHIP_BORDER = 1.dp

/** The space around a chip's text. */
private val CHIP_PADDING = 4.dp

/** The gap between chips. */
private val CHIP_GAP = 4.dp

/** The emoji reactions of [post] as a scrolling row of small chips; display only. */
@Composable
internal fun PostReactions(
    post: Post,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
    ) {
        post.reactions.forEach { ReactionChip(reaction = it) }
    }
}

/** One chip, `emoji count`, with an accent border when the signed-in account reacted. */
@Composable
private fun ReactionChip(
    reaction: Reaction,
    modifier: Modifier = Modifier,
) {
    val color = if (reaction.isMine) WiredTheme.colors.accent else WiredTheme.colors.borderIdle
    Text(
        text = "${reaction.emoji} ${reaction.count}",
        modifier =
            modifier
                .border(width = CHIP_BORDER, color = color, shape = RoundedCornerShape(CHIP_CORNER))
                .padding(CHIP_PADDING)
                .semantics { selected = reaction.isMine },
        color = WiredTheme.colors.foreground,
        style = MaterialTheme.typography.labelMedium,
    )
}
