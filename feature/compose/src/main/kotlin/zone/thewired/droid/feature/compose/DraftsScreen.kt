package zone.thewired.droid.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.datastore.StoredDraft
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import kotlin.time.Instant

/** The space around the content of the drafts list. */
private val DRAFTS_PADDING = 16.dp

/** The most lines of a draft's text a row shows. */
private const val PREVIEW_LINES = 3

/** The kept drafts of [state], each with `[resume]` and `[delete]`; a note when there are none. */
@Composable
internal fun DraftsScreen(
    state: DraftsUiState,
    now: Instant,
    actions: DraftsActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding(),
    ) {
        ScreenHeader(
            title = stringResource(R.string.compose_drafts),
            onBack = actions.onBack,
            account = state.accountHandle,
        )
        when {
            state.isLoading -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            state.drafts.isEmpty() -> {
                Text(
                    text = stringResource(R.string.drafts_empty),
                    modifier = Modifier.padding(DRAFTS_PADDING),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> {
                LazyColumn {
                    itemsIndexed(items = state.drafts, key = { _, draft -> draft.context }) { index, draft ->
                        if (index > 0) HorizontalDivider(color = WiredTheme.colors.borderIdle)
                        DraftRow(draft = draft, now = now, actions = actions)
                    }
                }
            }
        }
    }
    if (state.pendingDelete != null) DeleteDraftDialog(actions = actions)
}

/** One kept [draft]: what it is, when it was saved, the start of its text, and what can be done with it. */
@Composable
private fun DraftRow(
    draft: StoredDraft,
    now: Instant,
    actions: DraftsActions,
    modifier: Modifier = Modifier,
) {
    val target = draft.context.toDraftTarget()
    val kind =
        when {
            target.replyToId != null -> R.string.compose_reply_header
            target.quoteId != null -> R.string.compose_quote_header
            else -> R.string.compose_header
        }
    val hasText = draft.text.isNotBlank()
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = DRAFTS_PADDING, vertical = DRAFTS_PADDING / 2)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DRAFTS_PADDING / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(kind),
                color = WiredTheme.colors.accent,
                style = MaterialTheme.typography.labelMedium,
            )
            RelativeTime(then = draft.savedAt, now = now)
        }
        Text(
            text = if (hasText) draft.text else stringResource(R.string.drafts_no_text),
            color = if (hasText) WiredTheme.colors.foreground else WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = PREVIEW_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        Row {
            BracketButton(
                label = stringResource(R.string.drafts_resume),
                onClick = { actions.onResume(draft.context) },
            )
            BracketButton(
                label = stringResource(R.string.drafts_delete),
                onClick = { actions.onAskDelete(draft.context) },
            )
        }
    }
}

/** The dialog that asks whether the draft is really to be deleted. */
@Composable
private fun DeleteDraftDialog(
    actions: DraftsActions,
    modifier: Modifier = Modifier,
) {
    WiredAlertDialog(
        onDismissRequest = actions.onCancelDelete,
        confirmButton = {
            BracketButton(label = stringResource(R.string.drafts_delete), onClick = actions.onConfirmDelete)
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.drafts_keep), onClick = actions.onCancelDelete)
        },
        title = { PromptHeader(title = stringResource(R.string.drafts_delete_title)) },
        text = { Text(stringResource(R.string.drafts_delete_body)) },
    )
}
