package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.GlyphToolRow
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * One row of glyphs, one per filter, that fits the width; [selected] is lit, each is named for screen
 * readers, and [onSelect] gets the tapped one.
 */
@Composable
internal fun NotificationFilterRow(
    filters: FilterChoices,
    selected: NotificationFilter,
    onSelect: (NotificationFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlyphToolRow(
        toolCount = filters.items.size,
        modifier = modifier.fillMaxWidth().background(WiredTheme.colors.barBackground),
    ) {
        filters.items.forEach { filter ->
            GlyphButton(
                glyph = filter.glyph(),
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

/** The header text of the screen while this filter is chosen: the notifications, as a path into this filter. */
internal fun NotificationFilter.headerRes(): Int =
    when (this) {
        NotificationFilter.All -> R.string.notifications_header
        NotificationFilter.Mentions -> R.string.notifications_header_mentions
        NotificationFilter.Boosts -> R.string.notifications_header_boosts
        NotificationFilter.Favourites -> R.string.notifications_header_favourites
        NotificationFilter.Follows -> R.string.notifications_header_follows
        NotificationFilter.Polls -> R.string.notifications_header_polls
        NotificationFilter.Reactions -> R.string.notifications_header_reactions
    }

/** The glyph that draws this filter. */
private fun NotificationFilter.glyph(): Glyph =
    when (this) {
        NotificationFilter.All -> Glyph.Notifications
        NotificationFilter.Mentions -> Glyph.Mention
        NotificationFilter.Boosts -> Glyph.Boost
        NotificationFilter.Favourites -> Glyph.Favourite
        NotificationFilter.Follows -> Glyph.RelationFollowedBy
        NotificationFilter.Polls -> Glyph.Poll
        NotificationFilter.Reactions -> Glyph.React
    }
