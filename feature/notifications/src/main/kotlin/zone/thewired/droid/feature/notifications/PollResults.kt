package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Poll
import zone.thewired.droid.core.model.PollOption

/** The space around the results under an excerpt. */
private val RESULTS_PADDING = 12.dp

/** The number of whole percent in a full share. */
private const val FULL_SHARE = 100L

/** The votes of this option; a server that hides counts counts as none. */
private fun PollOption.votes(): Int = votesCount ?: 0

/** The share of [total] votes this option got, as a whole percentage rounded to the nearest; 0 when [total] is 0. */
internal fun PollOption.percentOf(total: Int): Int =
    if (total <= 0) 0 else ((votes() * FULL_SHARE * 2 + total) / (total * 2L)).toInt()

/**
 * The result of an ended [poll]: one line per option with its share of the votes. The options with
 * the most votes are in the accent colour, the others dim.
 */
@Composable
internal fun PollResults(
    poll: Poll,
    modifier: Modifier = Modifier,
) {
    val topVotes = poll.options.maxOfOrNull { it.votes() } ?: 0
    Column(modifier = modifier.padding(start = RESULTS_PADDING, end = RESULTS_PADDING, bottom = RESULTS_PADDING)) {
        poll.options.forEach { option ->
            Text(
                text = stringResource(R.string.notif_poll_option, option.title, option.percentOf(poll.votesCount)),
                color = if (option.votes() == topVotes) WiredTheme.colors.accent else WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
