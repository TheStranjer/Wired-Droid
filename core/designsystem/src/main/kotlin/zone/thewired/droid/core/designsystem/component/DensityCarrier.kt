package zone.thewired.droid.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Draws [content] with [density] as its [LocalDensity]. Dialogs, menus and sheets draw in their own window, which
 * Compose gives the system's density; the wrappers in this package hand the caller's density back through this.
 */
@Composable
internal fun DensityCarrier(
    density: Density,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDensity provides density, content = content)
}
