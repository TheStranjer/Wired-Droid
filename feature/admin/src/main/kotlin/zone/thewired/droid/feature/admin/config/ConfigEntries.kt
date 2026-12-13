package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.icon.Glyph
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** The space between an entry's name and its detail. */
private val DETAIL_SPACING = 8.dp

/** This list without the entry at [index]. */
internal fun <T> List<T>.without(index: Int): List<T> = filterIndexed { at, _ -> at != index }

/** Says that a list or a map holds nothing. */
@Composable
internal fun ConfigNoEntriesNote(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.admin_config_list_empty),
        modifier = modifier,
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** One entry of a compound setting: [name], then [detail] dim when it says something, and a remove button. */
@Composable
internal fun ConfigEntryLine(
    name: String,
    isEnabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String = "",
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FlowRow(
            modifier = Modifier.weight(weight = 1f),
            horizontalArrangement = Arrangement.spacedBy(DETAIL_SPACING),
        ) {
            Text(text = name, style = MaterialTheme.typography.bodyMedium)
            if (detail.isNotBlank()) {
                Text(text = "— $detail", color = WiredTheme.colors.dim, style = MaterialTheme.typography.bodyMedium)
            }
        }
        GlyphButton(
            glyph = Glyph.Close,
            label = stringResource(R.string.admin_config_remove, name),
            onClick = onRemove,
            enabled = isEnabled,
        )
    }
}

/** One line of text for a new or edited entry, labelled [label]. */
@Composable
internal fun ConfigEntryField(
    label: String,
    text: String,
    isEnabled: Boolean,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        modifier = modifier.fillMaxWidth(),
        enabled = isEnabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(text = label) },
        singleLine = true,
    )
}

/**
 * Two fields named by [labels] and a button that adds what they hold, trimmed, then clears them. The first field is
 * required: while it is blank the button does nothing.
 */
@Composable
internal fun AddPairForm(
    labels: PairLabels,
    isEnabled: Boolean,
    onAdd: (Pair<String, String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    Column(modifier = modifier) {
        ConfigEntryField(
            label = stringResource(labels.first),
            text = first,
            isEnabled = isEnabled,
            onTextChange = { first = it },
        )
        ConfigEntryField(
            label = stringResource(labels.second),
            text = second,
            isEnabled = isEnabled,
            onTextChange = { second = it },
        )
        BracketButton(
            label = stringResource(R.string.admin_config_add),
            onClick = {
                if (first.isNotBlank()) {
                    onAdd(first.trim() to second.trim())
                    first = ""
                    second = ""
                }
            },
            enabled = isEnabled,
        )
    }
}
