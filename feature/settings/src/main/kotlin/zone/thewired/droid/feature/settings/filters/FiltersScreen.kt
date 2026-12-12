package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.session.ContentFilter
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.settings.R
import kotlin.time.Instant

/** The space beside the screen's text and buttons. */
private val SCREEN_PADDING = 12.dp

/** The space between the facts about a filter. */
private val FACT_GAP = 8.dp

/** The thickness of the line under each filter. */
private val DIVIDER_THICKNESS = 1.dp

/** The key of the row that says there are no filters, or that they are on their way. */
private const val PLACEHOLDER_KEY = "wired:filters:placeholder"

/**
 * The account's content filters: one row per filter with its title, keyword count, places and action, and buttons
 * to edit or delete it, plus a button to add one. [now] marks filters that have expired; [account] is the handle the
 * header shows.
 */
@Composable
public fun FiltersScreen(
    state: FiltersUiState,
    actions: FiltersActions,
    now: Instant,
    modifier: Modifier = Modifier,
    account: String? = null,
) {
    var confirmingId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(title = stringResource(R.string.filters_title), onBack = actions.onBack, account = account)
        state.error?.let { error ->
            ErrorBanner(message = error.label(), onRetry = actions.onRetry, onDismiss = actions.onDismissError)
        }
        if (!state.hasFilterGroups) {
            Text(
                text = stringResource(R.string.filters_hide_only),
                modifier = Modifier.padding(horizontal = SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        BracketButton(
            label = stringResource(R.string.filters_add),
            onClick = actions.onAdd,
            modifier = Modifier.padding(horizontal = SCREEN_PADDING),
        )
        FilterList(
            state = state,
            now = now,
            onEdit = actions.onEdit,
            onDelete = { confirmingId = it },
            modifier = Modifier.weight(1f),
        )
        confirmingId?.let { filterId ->
            DeleteFilterDialog(
                onConfirm = {
                    actions.onDelete(filterId)
                    confirmingId = null
                },
                onDismiss = { confirmingId = null },
            )
        }
    }
}

/** The scrolling rows of [state]'s filters, or what stands in for them when there are none. */
@Composable
private fun FilterList(
    state: FiltersUiState,
    now: Instant,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(state.filters, key = { it.id }) { filter ->
            FilterRow(
                filter = filter,
                now = now,
                onEdit = { onEdit(filter.id) },
                onDelete = { onDelete(filter.id) },
            )
        }
        if (state.filters.isEmpty()) {
            item(key = PLACEHOLDER_KEY) { NoFilters(isLoading = state.isLoading) }
        }
    }
}

/** What stands in for the rows: a progress bar while the filters load, else a note that there are none. */
@Composable
private fun NoFilters(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isLoading) {
        LinearProgressIndicator(modifier = modifier.fillMaxWidth().padding(SCREEN_PADDING))
    } else {
        Text(
            text = stringResource(R.string.filters_empty),
            modifier = modifier.padding(SCREEN_PADDING),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * One filter: its title, then its keyword count, places, action and, once [now] has passed its expiry, a note that it
 * expired, then the buttons that edit and delete it, over a line.
 */
@Composable
private fun FilterRow(
    filter: ContentFilter,
    now: Instant,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = filter.title,
            modifier = Modifier.padding(horizontal = SCREEN_PADDING),
            color = WiredTheme.colors.foreground,
            style = MaterialTheme.typography.titleSmall,
        )
        FilterSummary(filter = filter, now = now)
        Row(modifier = Modifier.padding(horizontal = SCREEN_PADDING)) {
            BracketButton(label = stringResource(R.string.filters_edit), onClick = onEdit)
            BracketButton(label = stringResource(R.string.filters_delete), onClick = onDelete)
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** The line of facts about [filter], wrapping where the screen is narrow. */
@Composable
private fun FilterSummary(
    filter: ContentFilter,
    now: Instant,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = SCREEN_PADDING),
        horizontalArrangement = Arrangement.spacedBy(FACT_GAP),
    ) {
        val count = filter.keywords.size
        val dim = WiredTheme.colors.dim
        Fact(text = pluralStringResource(R.plurals.filters_keyword_count, count, count), color = dim)
        FilterContext.entries.forEach { context ->
            if (context in filter.contexts) Fact(text = context.label(), color = dim)
        }
        Fact(text = filter.action.label(), color = dim)
        if (filter.expiresAt?.let { it <= now } == true) {
            Fact(text = stringResource(R.string.filters_expired), color = WiredTheme.colors.error)
        }
    }
}

/** One fact about a filter, in the small monospace face. */
@Composable
private fun Fact(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(text = text, modifier = modifier, color = color, style = MaterialTheme.typography.labelSmall)
}

/** Asks whether to delete a filter; [onConfirm] deletes it, [onDismiss] keeps it. */
@Composable
private fun DeleteFilterDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { BracketButton(label = stringResource(R.string.filters_delete), onClick = onConfirm) },
        dismissButton = { BracketButton(label = stringResource(R.string.filters_delete_keep), onClick = onDismiss) },
        title = { Text(text = stringResource(R.string.filters_delete_title)) },
        text = {
            Text(
                text = stringResource(R.string.filters_delete_body),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
    )
}
