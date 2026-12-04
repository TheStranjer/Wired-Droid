package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.feature.settings.R
import zone.thewired.droid.feature.settings.SwitchRow

/** The space between the keyword rows and their parts. */
private val KEYWORD_SPACING = 8.dp

/**
 * The keywords being edited: per row its text and whether it matches whole words only. Where filters hold several
 * ([hasFilterGroups]), a button adds a row and, while there are several, each row has one that removes it.
 */
@Composable
internal fun FilterKeywordRows(
    keywords: SnapshotStateList<KeywordRow>,
    hasFilterGroups: Boolean,
    actions: FilterEditorActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KEYWORD_SPACING)) {
        PromptHeader(title = stringResource(R.string.filter_editor_keywords))
        keywords.forEachIndexed { index, row ->
            key(row.text) {
                OutlinedTextField(
                    state = row.text,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.filter_editor_keyword)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
                SwitchRow(
                    label = stringResource(R.string.filter_editor_whole_word),
                    isChecked = row.isWholeWord,
                    onCheckedChange = { actions.onSetWholeWord(index, it) },
                )
                if (hasFilterGroups && keywords.size > 1) {
                    BracketButton(
                        label = stringResource(R.string.filter_editor_keyword_remove),
                        onClick = { actions.onRemoveKeyword(index) },
                    )
                }
            }
        }
        if (hasFilterGroups) {
            BracketButton(
                label = stringResource(R.string.filter_editor_keyword_add),
                onClick = actions.onAddKeyword,
            )
        }
    }
}
