package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R
import java.time.ZoneId

/** The space beside the new button and around the empty message. */
private val SCREEN_PADDING = 12.dp

/** The key of the row that says there are no announcements. */
private const val EMPTY_KEY = "wired:admin-announcements:empty"

/** The server's announcements, newest first, each with when it shows and buttons to edit or delete it. */
@Composable
public fun AnnouncementsScreen(
    account: String?,
    state: AnnouncementsUiState,
    announcements: LazyPagingItems<AdminAnnouncement>,
    actions: AnnouncementsActions,
    modifier: Modifier = Modifier,
    zone: ZoneId = ZoneId.systemDefault(),
) {
    // Read here, not inside the list, so the screen itself redraws when the list turns out empty or not.
    val isEmpty = announcements.loadState.refresh is LoadState.NotLoading && announcements.itemCount == 0
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(
            title = stringResource(R.string.admin_section_announcements),
            onBack = actions.onBack,
            account = account,
        )
        BracketButton(
            label = stringResource(R.string.admin_announcement_new),
            onClick = { actions.onEdit(null) },
            modifier = Modifier.padding(horizontal = SCREEN_PADDING),
        )
        state.error?.let { ErrorBanner(message = it.label(), onDismiss = actions.onDismissError) }
        LazyColumn(modifier = Modifier.weight(1f)) {
            announcementRows(announcements = announcements, zone = zone, isBusy = state.isBusy, actions = actions)
            announcementsFooter(announcements = announcements, isEmpty = isEmpty)
        }
    }
}

/** The announcements, with their times in [zone]; their buttons wait while [isBusy]. */
private fun LazyListScope.announcementRows(
    announcements: LazyPagingItems<AdminAnnouncement>,
    zone: ZoneId,
    isBusy: Boolean,
    actions: AnnouncementsActions,
) {
    items(count = announcements.itemCount, key = announcements.itemKey { it.id }) { index ->
        announcements[index]?.let { announcement ->
            AnnouncementRow(
                announcement = announcement,
                zone = zone,
                isBusy = isBusy,
                onEdit = { actions.onEdit(announcement.id) },
                onDelete = { actions.onDelete(announcement.id) },
            )
        }
    }
}

/** What follows the announcements: that there are none when [isEmpty], else how their paging is going. */
private fun LazyListScope.announcementsFooter(
    announcements: LazyPagingItems<AdminAnnouncement>,
    isEmpty: Boolean,
) {
    // The shared footer has an empty message of its own, so an empty list gets only this one.
    if (isEmpty) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.admin_announcements_empty),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(announcements)
    }
}
