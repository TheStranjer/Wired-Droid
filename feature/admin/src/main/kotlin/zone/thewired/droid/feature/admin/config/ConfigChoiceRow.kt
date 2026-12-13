package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.WiredDropdownMenu
import zone.thewired.droid.core.protocol.admin.ConfigValue
import zone.thewired.droid.feature.admin.R

/** A setting that is one of [ConfigRowModel.options]: a button that opens them as a menu. */
@Composable
internal fun ConfigChoiceRow(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.textOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { current ->
        ChoiceMenu(model = model, onChange = onChange, current = current)
    }
}

/** The button naming the [current] option, and the menu it opens. */
@Composable
private fun ChoiceMenu(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    current: String,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val unset = stringResource(R.string.admin_config_unset)
    Box {
        BracketButton(
            label = current.ifBlank { unset },
            onClick = { isExpanded = true },
            enabled = model.isEnabled,
        )
        WiredDropdownMenu(isExpanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            model.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = option, style = MaterialTheme.typography.labelLarge) },
                    onClick = {
                        isExpanded = false
                        onChange(ConfigValue.Text(option))
                    },
                )
            }
        }
    }
}
