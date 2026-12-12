package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity

/**
 * A Material 3 [DropdownMenu] whose items keep the app's text size, open while [isExpanded].
 *
 * The menu draws in a pop-up window, which Compose gives the system's [LocalDensity]; this gives the menu's
 * [content] the density from where it is called. Use it instead of [DropdownMenu] everywhere outside this module.
 * The architecture tests enforce that.
 *
 * A [containerColor] left unspecified is the menu's own, [MenuDefaults.containerColor]. It is resolved in the body
 * because a composable default adds a branch that no test can reach, which the diff coverage check rejects.
 */
@Composable
public fun WiredDropdownMenu(
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    DropdownMenu(
        expanded = isExpanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        containerColor = containerColor.takeOrElse { MenuDefaults.containerColor },
    ) {
        DensityCarrier(density = density) { content() }
    }
}
