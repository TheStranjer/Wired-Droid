package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/**
 * A Material 3 [ModalBottomSheet] on the bar background whose [content] keeps the app's text size.
 *
 * The sheet draws in its own window, which Compose gives the system's [LocalDensity]; this gives [content] the
 * density from where it is called. Use it instead of [ModalBottomSheet] everywhere outside this module. The
 * architecture tests enforce that.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun WiredModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        containerColor = WiredTheme.colors.barBackground,
    ) {
        DensityCarrier(density = density) { content() }
    }
}
