package zone.thewired.droid.feature.admin.config

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.feature.admin.R

/** A read-only row for a value whose shape the app cannot edit. */
@Composable
internal fun ConfigUnreadableRow(
    model: ConfigRowModel,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    ConfigRowFrame(
        label = model.label,
        modifier = modifier,
        description = model.description,
        isChanged = model.isChanged,
        onReset = onReset,
    ) {
        ConfigUnreadableNote()
    }
}

/** Says that the value cannot be edited here. */
@Composable
internal fun ConfigUnreadableNote() {
    Text(
        text = stringResource(R.string.admin_config_unreadable),
        color = WiredTheme.colors.dim,
        style = MaterialTheme.typography.bodyMedium,
    )
}
