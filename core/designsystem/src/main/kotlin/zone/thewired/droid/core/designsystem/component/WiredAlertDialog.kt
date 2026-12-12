package zone.thewired.droid.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * A Material 3 [AlertDialog] whose text keeps the app's text size.
 *
 * A dialog draws in its own window, which Compose gives the system's [LocalDensity]; that would drop the size
 * [TextScaleFrame] sets. This reads the density where it is called and gives it back to every slot. Use it instead
 * of [AlertDialog] everywhere outside this module. The architecture tests enforce that.
 */
@Composable
public fun WiredAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { DensityCarrier(density = density, content = confirmButton) },
        modifier = modifier,
        dismissButton = carry(slot = dismissButton, density = density),
        title = carry(slot = title, density = density),
        text = carry(slot = text, density = density),
    )
}

/** Wraps [slot] so that it draws with [density] as its [LocalDensity]; null when there is no slot. */
private fun carry(
    slot: (@Composable () -> Unit)?,
    density: Density,
): (@Composable () -> Unit)? {
    if (slot == null) return null
    val carried: @Composable () -> Unit = { DensityCarrier(density = density, content = slot) }
    return carried
}
