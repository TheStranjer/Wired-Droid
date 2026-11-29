package zone.thewired.droid.core.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption
import zone.thewired.droid.core.ui.R
import kotlin.math.roundToInt

/** What a share is out of. */
private const val PERCENT = 100

/** The height of the bar under an option. */
private val BAR_HEIGHT = 4.dp

/** The smallest height of a row the reader can tap. */
private val ROW_MIN_HEIGHT = 48.dp

/** The gap between the parts of the poll. */
private val POLL_GAP = 4.dp

/**
 * The share of the poll's votes that went to [option], as a percentage from
 * 0 to 100, or null when the server hides the option's count.
 */
internal fun pollShare(
    option: PollOption,
    poll: Poll,
): Int? {
    val votes = option.votesCount ?: return null
    if (poll.votesCount <= 0) return 0
    return (votes * PERCENT.toFloat() / poll.votesCount).roundToInt().coerceIn(minimumValue = 0, maximumValue = PERCENT)
}

/**
 * A poll: each option with its share and a bar when counts are known. While
 * the reader may still vote the options are selectable, one for a
 * single-choice poll and any number for a multiple-choice one, and a vote
 * button sends [PostAction.Vote]. A closed poll says so.
 */
@Composable
internal fun PollBlock(
    poll: Poll,
    onAction: (PostAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVotable = !poll.hasVoted && !poll.isExpired
    var selected by remember(poll.id) { mutableStateOf(emptyList<Int>()) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(POLL_GAP)) {
        poll.options.forEachIndexed { index, option ->
            val share = pollShare(option = option, poll = poll)
            val isOwn = index in poll.ownVotes
            if (isVotable) {
                SelectableOption(
                    isSelected = index in selected,
                    isMultipleChoice = poll.isMultipleChoice,
                    onToggle = { selected = toggleChoice(selected, index, poll.isMultipleChoice) },
                ) {
                    OptionBody(option = option, share = share, isOwn = isOwn)
                }
            } else {
                OptionBody(option = option, share = share, isOwn = isOwn)
            }
        }
        if (isVotable) {
            BracketButton(
                label = stringResource(R.string.poll_vote),
                onClick = { onAction(PostAction.Vote(selected.sorted())) },
                enabled = selected.isNotEmpty(),
            )
        }
        if (poll.isExpired) {
            Text(
                text = stringResource(R.string.poll_closed),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** The choices after the reader taps [index]: toggled in a multiple-choice poll, the only one otherwise. */
private fun toggleChoice(
    choices: List<Int>,
    index: Int,
    isMultipleChoice: Boolean,
): List<Int> =
    when {
        !isMultipleChoice -> listOf(index)
        index in choices -> choices - index
        else -> choices + index
    }

/** An option's title, with its [share] and a bar proportional to it when the count is known. */
@Composable
private fun OptionBody(
    option: PollOption,
    share: Int?,
    isOwn: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = option.title,
                modifier = Modifier.weight(1f),
                color = if (isOwn) WiredTheme.colors.accent else WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (share != null) {
                Text(
                    text = stringResource(R.string.poll_percent, share),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (share != null) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction = share / PERCENT.toFloat())
                        .height(BAR_HEIGHT)
                        .background(WiredTheme.colors.accent),
            )
        }
    }
}

/** A row the reader can select: a radio button, or a checkbox when [isMultipleChoice], beside [content]. */
@Composable
private fun SelectableOption(
    isSelected: Boolean,
    isMultipleChoice: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val rowModifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .let { base ->
                if (isMultipleChoice) {
                    base.toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
                } else {
                    base.selectable(selected = isSelected, role = Role.RadioButton, onClick = onToggle)
                }
            }
    Row(modifier = rowModifier, verticalAlignment = Alignment.CenterVertically) {
        if (isMultipleChoice) {
            Checkbox(checked = isSelected, onCheckedChange = null)
        } else {
            RadioButton(selected = isSelected, onClick = null)
        }
        Box(modifier = Modifier.weight(1f)) { content() }
    }
}
