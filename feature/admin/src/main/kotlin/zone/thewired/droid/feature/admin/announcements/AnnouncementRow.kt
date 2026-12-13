package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.feature.admin.R
import java.time.ZoneId

/** The space at the sides of a row. */
private val ROW_SIDE_PADDING = 16.dp

/** The space above and below a row. */
private val ROW_END_PADDING = 8.dp

/** How many lines of an announcement's text a row shows. */
private const val MAX_TEXT_LINES = 4

/** One announcement: its text, when it shows, an all-day tag, and edit and delete buttons; delete asks first. */
@Composable
internal fun AnnouncementRow(
    announcement: AdminAnnouncement,
    zone: ZoneId,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = ROW_SIDE_PADDING, vertical = ROW_END_PADDING)) {
        Text(
            text = announcement.text,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = MAX_TEXT_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = windowText(announcement = announcement, zone = zone),
                modifier = Modifier.weight(1f),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.labelMedium,
            )
            if (announcement.isAllDay) {
                Text(
                    text = stringResource(R.string.admin_announcement_all_day),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Row {
            BracketButton(
                label = stringResource(R.string.admin_announcement_edit),
                onClick = onEdit,
                enabled = !isBusy,
            )
            BracketButton(
                label = stringResource(R.string.admin_emoji_delete),
                onClick = { isAsking = true },
                enabled = !isBusy,
            )
        }
        if (isAsking) {
            DeleteAnnouncementDialog(
                onConfirm = {
                    onDelete()
                    isAsking = false
                },
                onDismiss = { isAsking = false },
            )
        }
    }
}

/** When [announcement] shows, as a sentence with its times in [zone]. */
@Composable
private fun windowText(
    announcement: AdminAnnouncement,
    zone: ZoneId,
): String {
    val start = announcement.startsAt?.timeLabel(zone)
    val end = announcement.endsAt?.timeLabel(zone)
    return when {
        start != null && end != null -> stringResource(R.string.admin_announcement_between, start, end)
        start != null -> stringResource(R.string.admin_announcement_from, start)
        end != null -> stringResource(R.string.admin_announcement_until, end)
        else -> stringResource(R.string.admin_announcement_always)
    }
}

/** Asks before an announcement is deleted: confirming runs [onConfirm]; anything else runs [onDismiss]. */
@Composable
private fun DeleteAnnouncementDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(label = stringResource(R.string.admin_emoji_delete), onClick = onConfirm)
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_announcement_delete_title)) },
        text = {
            Text(
                text = stringResource(R.string.admin_announcement_delete_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
