package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.overlay.OverlayPresence
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportNote
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.ui.account.AccountRow
import zone.thewired.droid.core.ui.post.QuotedPostPreview
import zone.thewired.droid.feature.admin.R
import kotlin.time.Instant

/** The space between the parts of a section. */
private val SECTION_SPACING = 8.dp

/**
 * The reported account with the report's state tag, and who filed [report]. Tapping either calls [onOpenUser]
 * with its id, or does nothing when that is null.
 */
@Composable
internal fun ReportPeople(
    report: AdminReport,
    onOpenUser: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_report_target))
        AccountRow(account = report.target.author, onClick = { onOpenUser?.invoke(report.target.id) })
        Text(
            text = stringResource(report.state.labelRes()),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.labelMedium,
        )
        PromptHeader(title = stringResource(R.string.admin_report_reporter))
        AccountRow(account = report.reporter.author, onClick = { onOpenUser?.invoke(report.reporter.id) })
    }
}

/** When [report] was filed, as seen at [now], and what the reporter wrote, as plain text. */
@Composable
internal fun ReportComment(
    report: AdminReport,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_report_comment))
        RelativeTime(then = report.createdAt, now = now)
        // The reporter's words are plain text, never markup.
        val hasComment = report.comment.isNotBlank()
        Text(
            text = if (hasComment) report.comment else stringResource(R.string.admin_report_no_comment),
            color = if (hasComment) WiredTheme.colors.foreground else WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The posts [report] is about, each drawn as a quote would show it, dated against [now]. */
@Composable
internal fun ReportPosts(
    report: AdminReport,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_report_posts))
        report.posts.forEach { QuotedPostPreview(post = it, now = now) }
    }
}

/** The buttons that move a report on from [state] through [onSetState], disabled while [isBusy]. */
@Composable
internal fun ReportStateButtons(
    state: AdminReportState,
    isBusy: Boolean,
    onSetState: (AdminReportState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_report_actions))
        FlowRow {
            state.moves().forEach { (next, label) ->
                BracketButton(label = stringResource(label), onClick = { onSetState(next) }, enabled = !isBusy)
            }
        }
    }
}

/** The states a report in this state can be moved to, each with the label of the button that moves it. */
private fun AdminReportState.moves(): List<Pair<AdminReportState, Int>> =
    when (this) {
        AdminReportState.Open -> {
            listOf(
                AdminReportState.Resolved to R.string.admin_report_resolve,
                AdminReportState.Closed to R.string.admin_report_close,
            )
        }

        AdminReportState.Resolved, AdminReportState.Closed -> {
            listOf(AdminReportState.Open to R.string.admin_report_reopen)
        }
    }

/** Who handles [report], with the button that takes it or lets it go through [actions], disabled while [isBusy]. */
@Composable
internal fun ReportAssignment(
    report: AdminReport,
    isBusy: Boolean,
    actions: ReportActions,
    modifier: Modifier = Modifier,
) {
    val assignee = report.assignee
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        Text(
            text =
                assignee?.let { stringResource(R.string.admin_report_assigned, it.author.handle.toString()) }
                    ?: stringResource(R.string.admin_report_unassigned),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        val label = if (assignee == null) R.string.admin_report_assign else R.string.admin_report_unassign
        BracketButton(
            label = stringResource(label),
            onClick = if (assignee == null) actions.onAssignToSelf else actions.onUnassign,
            enabled = !isBusy,
        )
    }
}

/**
 * The moderators' notes on [report], dated against [now], each with a button that deletes it after asking, then the
 * field holding [noteDraft] and the button that adds it. The buttons call [actions] and are disabled while [isBusy].
 */
@Composable
internal fun ReportNotes(
    report: AdminReport,
    noteDraft: TextFieldState,
    isBusy: Boolean,
    now: Instant,
    actions: ReportActions,
    modifier: Modifier = Modifier,
) {
    var confirming by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SECTION_SPACING)) {
        PromptHeader(title = stringResource(R.string.admin_report_notes))
        if (report.notes.isEmpty()) {
            Text(
                text = stringResource(R.string.admin_report_no_notes),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        report.notes.forEach { note ->
            ReportNote(note = note, now = now, isBusy = isBusy, onDelete = { confirming = note.id })
        }
        OutlinedTextField(
            state = noteDraft,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.admin_report_note_field)) },
        )
        BracketButton(
            label = stringResource(R.string.admin_report_note_add),
            onClick = actions.onAddNote,
            enabled = !isBusy,
        )
        confirming?.let { noteId ->
            NoteDeleteDialog(
                onConfirm = {
                    actions.onDeleteNote(noteId)
                    confirming = null
                },
                onDismiss = { confirming = null },
            )
        }
    }
}

/** One [note]: who wrote it, its age at [now], what it says and the button that calls [onDelete]. */
@Composable
private fun ReportNote(
    note: AdminReportNote,
    now: Instant,
    isBusy: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        note.authorNickname?.let { nickname ->
            Text(
                text = nickname,
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        RelativeTime(then = note.createdAt, now = now)
        Text(
            text = note.content,
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.bodyMedium,
        )
        BracketButton(
            label = stringResource(R.string.admin_report_note_delete),
            onClick = onDelete,
            enabled = !isBusy,
        )
    }
}

/** Asks before a note is deleted: confirming runs [onConfirm]; cancelling or going back runs [onDismiss]. */
@Composable
private fun NoteDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverlayPresence()
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(label = stringResource(R.string.admin_report_note_delete), onClick = onConfirm)
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.admin_report_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.admin_report_note_delete_title)) },
        text = {
            Text(
                text = stringResource(R.string.admin_report_note_delete_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
