package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.feature.admin.R

/** A setting that is a list of texts: a removable line each, and a field that adds another. */
@Composable
internal fun ConfigListRow(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.textsOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { texts ->
        if (texts.isEmpty()) ConfigNoEntriesNote()
        texts.forEachIndexed { index, item ->
            ConfigEntryLine(
                name = item,
                isEnabled = model.isEnabled,
                onRemove = { onChange(textItems(texts.without(index))) },
            )
        }
        AddEntryForm(isEnabled = model.isEnabled, onAdd = { onChange(textItems(texts + it)) })
    }
}

/** The list value holding [texts]. */
private fun textItems(texts: List<String>): ConfigValue = ConfigValue.Items(texts.map(ConfigValue::Text))

/** A field and a button that adds what it holds, trimmed, then clears it; blank text is not added. */
@Composable
private fun AddEntryForm(
    isEnabled: Boolean,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    Column(modifier = modifier) {
        ConfigEntryField(
            label = stringResource(R.string.admin_config_new_entry),
            text = draft,
            isEnabled = isEnabled,
            onTextChange = { draft = it },
        )
        BracketButton(
            label = stringResource(R.string.admin_config_add),
            onClick = {
                if (draft.isNotBlank()) {
                    onAdd(draft.trim())
                    draft = ""
                }
            },
            enabled = isEnabled,
        )
    }
}
