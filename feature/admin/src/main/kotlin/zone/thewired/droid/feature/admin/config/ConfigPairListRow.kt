package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.protocol.admin.ConfigValue

/**
 * A setting that is a list of pairs, some with only their first half: a removable line each, and two fields named by
 * [labels] that add another.
 */
@Composable
internal fun ConfigPairListRow(
    model: ConfigRowModel,
    labels: PairLabels,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.pairsOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { pairs ->
        if (pairs.isEmpty()) ConfigNoEntriesNote()
        pairs.forEachIndexed { index, (first, second) ->
            ConfigEntryLine(
                name = first,
                isEnabled = model.isEnabled,
                onRemove = { onChange(pairItems(pairs.without(index))) },
                detail = second,
            )
        }
        AddPairForm(labels = labels, isEnabled = model.isEnabled, onAdd = { onChange(pairItems(pairs + it)) })
    }
}

/** The list value holding [pairs]; a pair with a blank second half is written as its first alone. */
private fun pairItems(pairs: List<Pair<String, String>>): ConfigValue =
    ConfigValue.Items(
        pairs.map { pair -> if (pair.second.isBlank()) ConfigValue.Text(pair.first) else pair.toTuple() },
    )
