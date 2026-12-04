package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** The space between two chips. */
private val CHIP_GAP = 4.dp

/**
 * The line of filters the reader can pick, scrolling sideways; [selected] is lit and [onSelect] gets the
 * tapped one.
 */
@Composable
internal fun NotificationFilterChips(
    filters: FilterChoices,
    selected: NotificationFilter,
    onSelect: (NotificationFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(WiredTheme.colors.barBackground)
                .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
    ) {
        filters.items.forEach { filter ->
            BracketButton(
                label = stringResource(filter.label()),
                onClick = { onSelect(filter) },
                isActive = filter == selected,
            )
        }
    }
}

/** The label of this filter. */
private fun NotificationFilter.label(): Int =
    when (this) {
        NotificationFilter.All -> R.string.notifications_filter_all
        NotificationFilter.Mentions -> R.string.notifications_filter_mentions
        NotificationFilter.Boosts -> R.string.notifications_filter_boosts
        NotificationFilter.Favourites -> R.string.notifications_filter_favourites
        NotificationFilter.Follows -> R.string.notifications_filter_follows
        NotificationFilter.Polls -> R.string.notifications_filter_polls
        NotificationFilter.Reactions -> R.string.notifications_filter_reactions
    }
