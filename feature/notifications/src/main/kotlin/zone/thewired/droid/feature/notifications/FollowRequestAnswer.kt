package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between the two buttons. */
private val ANSWER_GAP = 8.dp

/**
 * The answer to a follow request: `[accept]` and `[reject]` while [answer] is null, which call [onAnswer], and once
 * answered a line that says how.
 */
@Composable
internal fun FollowRequestAnswer(
    answer: FollowAnswer?,
    onAnswer: (FollowAnswer) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (answer == null) {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(ANSWER_GAP)) {
            BracketButton(
                label = stringResource(R.string.follow_request_accept),
                onClick = { onAnswer(FollowAnswer.Accepted) },
            )
            BracketButton(
                label = stringResource(R.string.follow_request_reject),
                onClick = { onAnswer(FollowAnswer.Rejected) },
            )
        }
    } else {
        val line =
            if (answer == FollowAnswer.Accepted) {
                R.string.follow_request_accepted
            } else {
                R.string.follow_request_rejected
            }
        Text(
            text = stringResource(line),
            modifier = modifier,
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
