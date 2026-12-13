package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** A setting that is any of [ConfigRowModel.options]: one button each, lit while chosen. */
@Composable
internal fun ConfigChoicesRow(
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
    ) { chosen ->
        FlowRow {
            model.options.forEach { option ->
                BracketButton(
                    label = option,
                    onClick = { onChange(chosen.toggled(option = option, options = model.options)) },
                    isActive = option in chosen,
                    enabled = model.isEnabled,
                )
            }
        }
    }
}

/**
 * These choices with [option] flipped, in the order of [options]. A choice the server holds but does not offer is
 * kept, after the others, so that editing does not drop it.
 */
private fun List<String>.toggled(
    option: String,
    options: List<String>,
): ConfigValue {
    val flipped = if (option in this) this - option else this + option
    val offered = options.filter { it in flipped }
    val others = flipped.filterNot { it in options }
    return ConfigValue.Items((offered + others).map(ConfigValue::Text))
}
