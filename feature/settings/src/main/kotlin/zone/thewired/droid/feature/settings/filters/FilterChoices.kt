package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.feature.settings.R
import zone.thewired.droid.feature.settings.SwitchRow

/** The space between the groups of choices and their parts. */
private val CHOICE_SPACING = 8.dp

/**
 * Where the filter applies, what it does and how long it lasts, as [state] has them. Without filter groups there is no
 * account context and no action to choose; keeping the current expiry is offered only when there is one.
 */
@Composable
internal fun FilterChoices(
    state: FilterEditorUiState,
    actions: FilterEditorActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CHOICE_SPACING)) {
        PromptHeader(title = stringResource(R.string.filter_editor_contexts))
        FilterContext.entries.forEach { context ->
            if (state.hasFilterGroups || context != FilterContext.Account) {
                SwitchRow(
                    label = context.label(),
                    isChecked = context in state.contexts,
                    onCheckedChange = { actions.onSetContext(context, it) },
                )
            }
        }
        PromptHeader(title = stringResource(R.string.filter_editor_action))
        if (state.hasFilterGroups) {
            ActionChoice(selected = state.action, onSelect = actions.onSetAction)
        } else {
            Text(
                text = stringResource(R.string.filter_editor_hide_only),
                color = WiredTheme.colors.foreground,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        PromptHeader(title = stringResource(R.string.filter_editor_expiry))
        ExpiryChoice(selected = state.expiry, isKeptOffered = state.expiresAt != null, onSelect = actions.onSetExpiry)
    }
}

/** One button per action, the [selected] one marked. */
@Composable
private fun ActionChoice(
    selected: FilterAction,
    onSelect: (FilterAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier.fillMaxWidth()) {
        FilterAction.entries.forEach { action ->
            BracketButton(label = action.label(), onClick = { onSelect(action) }, isActive = selected == action)
        }
    }
}

/** One button per expiry, the [selected] one marked; [FilterExpiry.Kept] only when [isKeptOffered]. */
@Composable
private fun ExpiryChoice(
    selected: FilterExpiry,
    isKeptOffered: Boolean,
    onSelect: (FilterExpiry) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier.fillMaxWidth()) {
        FilterExpiry.entries.forEach { expiry ->
            if (isKeptOffered || expiry != FilterExpiry.Kept) {
                BracketButton(label = expiry.label(), onClick = { onSelect(expiry) }, isActive = selected == expiry)
            }
        }
    }
}
