package zone.thewired.droid.feature.admin.config

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.protocol.admin.ConfigValue

/** The least height of the row that flips the switch. */
private val SWITCH_ROW_HEIGHT = 48.dp

/** A setting that is on or off: a switch whose whole row toggles it. */
@Composable
internal fun ConfigFlagRow(
    model: ConfigRowModel,
    onChange: (ConfigValue) -> Unit,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigEditorFrame(
        model = model,
        shown = model.value.flagOrNull(),
        modifier = modifier,
        onReset = onReset,
    ) { isOn ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = SWITCH_ROW_HEIGHT)
                    .semantics { contentDescription = model.label }
                    .toggleable(
                        value = isOn,
                        enabled = model.isEnabled,
                        role = Role.Switch,
                        onValueChange = { onChange(ConfigValue.Flag(it)) },
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.weight(weight = 1f))
            Switch(checked = isOn, onCheckedChange = null, enabled = model.isEnabled)
        }
    }
}
