package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** A setting that is two texts read together: a field each, named by [labels]. */
@Composable
internal fun ConfigPairRow(
    model: ConfigRowModel,
    labels: PairLabels,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.pairOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { (first, second) ->
        ConfigEntryField(
            label = stringResource(labels.first),
            text = first,
            isEnabled = model.isEnabled,
            onTextChange = { onChange((it to second).toTuple()) },
        )
        ConfigEntryField(
            label = stringResource(labels.second),
            text = second,
            isEnabled = model.isEnabled,
            onTextChange = { onChange((first to it).toTuple()) },
        )
    }
}

/** This pair as the server's tuple of two texts. */
internal fun Pair<String, String>.toTuple(): ConfigValue =
    ConfigValue.Tuple(listOf(ConfigValue.Text(first), ConfigValue.Text(second)))
