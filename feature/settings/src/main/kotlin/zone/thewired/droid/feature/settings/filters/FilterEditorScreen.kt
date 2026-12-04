package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.feature.settings.R

/** The space beside the form. */
private val FORM_PADDING = 12.dp

/** The space between the parts of the form. */
private val FORM_SPACING = 8.dp

/**
 * The editor of one content filter: its title and keywords, typed into [title] and [keywords], and the places, action
 * and expiry from [state]. [isNew] picks the header's title.
 */
@Composable
public fun FilterEditorScreen(
    state: FilterEditorUiState,
    title: TextFieldState,
    keywords: SnapshotStateList<KeywordRow>,
    actions: FilterEditorActions,
    isNew: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WiredTheme.colors.background)
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
    ) {
        val heading = if (isNew) R.string.filter_editor_new else R.string.filter_editor_edit
        ScreenHeader(title = stringResource(heading), onBack = actions.onCancel)
        state.error?.let { error -> ErrorBanner(message = error.label()) }
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(FORM_PADDING))
        } else {
            FilterForm(state = state, title = title, keywords = keywords, actions = actions)
        }
    }
}

/** Everything under the header once the filter is there to edit, ending with what is wrong and the save button. */
@Composable
private fun FilterForm(
    state: FilterEditorUiState,
    title: TextFieldState,
    keywords: SnapshotStateList<KeywordRow>,
    actions: FilterEditorActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(FORM_PADDING),
        verticalArrangement = Arrangement.spacedBy(FORM_SPACING),
    ) {
        if (state.hasFilterGroups) {
            OutlinedTextField(
                state = title,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.filter_editor_title)) },
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        }
        FilterKeywordRows(keywords = keywords, hasFilterGroups = state.hasFilterGroups, actions = actions)
        FilterChoices(state = state, actions = actions)
        state.problem?.let { problem ->
            Text(
                text = problem.label(),
                color = WiredTheme.colors.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        BracketButton(
            label = stringResource(if (state.isSaving) R.string.filter_editor_saving else R.string.filter_editor_save),
            onClick = actions.onSave,
            enabled = !state.isSaving,
        )
    }
}
