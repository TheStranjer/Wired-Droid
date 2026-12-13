package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between the card's parts and around its tags. */
private val CARD_GAP = 8.dp

/** The width of the line around the card. */
private val CARD_BORDER = 1.dp

/**
 * The interest picker: a heading, a line on what it does, [picker]'s tags as toggles and the buttons to follow the
 * picked ones or skip, wired to [actions].
 */
@Composable
internal fun InterestPickerCard(
    picker: InterestPickerState,
    actions: TimelineActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(HEADER_PADDING)
                .border(CARD_BORDER, WiredTheme.colors.borderIdle)
                .padding(HEADER_PADDING),
        verticalArrangement = Arrangement.spacedBy(CARD_GAP),
    ) {
        PromptHeader(title = stringResource(R.string.timeline_interests_title))
        Text(
            text = stringResource(R.string.timeline_interests_body),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            picker.tags.forEach { tag ->
                BracketButton(
                    label = stringResource(R.string.timeline_interests_tag, tag),
                    onClick = { actions.onToggleInterest(tag) },
                    isActive = tag in picker.chosen,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            BracketButton(
                label = stringResource(R.string.timeline_interests_follow),
                onClick = actions.onFollowInterests,
                enabled = picker.chosen.isNotEmpty() && !picker.isFollowing,
            )
            BracketButton(label = stringResource(R.string.timeline_interests_skip), onClick = actions.onSkipInterests)
        }
    }
}
