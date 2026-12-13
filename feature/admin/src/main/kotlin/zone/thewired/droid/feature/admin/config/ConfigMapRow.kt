package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.protocol.admin.ConfigValue

/**
 * A setting that maps names to texts: a removable line each, and two fields that add a name or, for a name already
 * there, replace its value.
 */
@Composable
internal fun ConfigMapRow(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.entriesOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { entries ->
        if (entries.isEmpty()) ConfigNoEntriesNote()
        entries.forEach { (name, text) ->
            ConfigEntryLine(
                name = name,
                isEnabled = model.isEnabled,
                onRemove = { onChange(model.value.withEntries(entries.toMap() - name)) },
                detail = text,
            )
        }
        AddPairForm(
            labels = PairLabels.NameValue,
            isEnabled = model.isEnabled,
            onAdd = { onChange(model.value.withEntries(entries.toMap() + it)) },
        )
    }
}

/**
 * A map of [entries] of the type this value was read as. An empty value that was neither (the server's null or `[]`)
 * becomes a keyword list.
 */
private fun ConfigValue.withEntries(entries: Map<String, String>): ConfigValue {
    val texts = entries.mapValues { ConfigValue.Text(it.value) }
    return if (this is ConfigValue.Dictionary) ConfigValue.Dictionary(texts) else ConfigValue.Keyword(texts)
}
