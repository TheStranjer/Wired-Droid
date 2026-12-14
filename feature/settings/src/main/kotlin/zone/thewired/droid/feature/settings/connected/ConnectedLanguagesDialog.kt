package zone.thewired.droid.feature.settings.connected

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.WiredAlertDialog
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.settings.R

/** The tallest the list of languages grows before it scrolls. */
private val LIST_MAX_HEIGHT = 360.dp

/** The space between a row's checkbox and its label. */
private val CHECKBOX_GAP = 12.dp

/**
 * Picks which languages Connected keeps, starting with [kept] checked and offering [connectedLanguageChoices] of
 * them and [deviceLanguages]. Saving calls [onSave] with the picked codes in the order they were picked, at most
 * [MAX_LANGUAGES] and at least one; cancelling calls [onDismiss].
 */
@Composable
internal fun ConnectedLanguagesDialog(
    kept: LanguageCodes,
    deviceLanguages: LanguageCodes,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var chosen by rememberSaveable { mutableStateOf(kept.codes) }
    val choices =
        remember(key1 = kept, key2 = deviceLanguages) {
            LanguageCodes(connectedLanguageChoices(kept = kept.codes, deviceLanguages = deviceLanguages.codes))
        }
    WiredAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            BracketButton(
                label = stringResource(R.string.connected_languages_save),
                onClick = { onSave(chosen) },
                enabled = chosen.isNotEmpty(),
            )
        },
        modifier = modifier,
        dismissButton = {
            BracketButton(label = stringResource(R.string.connected_languages_cancel), onClick = onDismiss)
        },
        title = { PromptHeader(title = stringResource(R.string.connected_languages_pick_title)) },
        text = { LanguageList(choices = choices, chosen = LanguageCodes(chosen), onChoose = { chosen = it }) },
    )
}

/**
 * How many of [MAX_LANGUAGES] are picked, above one checkbox row per language of [choices]. Checking adds the
 * language to the end of [chosen], unchecking removes it, and [onChoose] gets the result.
 */
@Composable
private fun LanguageList(
    choices: LanguageCodes,
    chosen: LanguageCodes,
    onChoose: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val picked = chosen.codes
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text =
                pluralStringResource(
                    id = R.plurals.connected_languages_count,
                    count = picked.size,
                    picked.size,
                    MAX_LANGUAGES,
                ),
            color = WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyMedium,
        )
        LazyColumn(modifier = Modifier.heightIn(max = LIST_MAX_HEIGHT)) {
            items(items = choices.codes, key = { it }) { code ->
                LanguageRow(
                    label = stringResource(R.string.connected_language_row, languageName(code), code),
                    isChecked = code in picked,
                    onCheckedChange = { isChecked -> onChoose(if (isChecked) picked + code else picked - code) },
                    isEnabled = code in picked || picked.size < MAX_LANGUAGES,
                )
            }
        }
    }
}

/** A labelled checkbox whose whole row toggles it while [isEnabled], at least 48dp tall. */
@Composable
private fun LanguageRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = isChecked,
                    enabled = isEnabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
        horizontalArrangement = Arrangement.spacedBy(CHECKBOX_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = isChecked, onCheckedChange = null, enabled = isEnabled)
        Text(
            text = label,
            color = if (isEnabled) WiredTheme.colors.foreground else WiredTheme.colors.dim,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
