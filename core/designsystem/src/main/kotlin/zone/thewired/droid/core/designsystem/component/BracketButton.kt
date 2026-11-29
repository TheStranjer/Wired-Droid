package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import zone.thewired.droid.core.designsystem.theme.WiredTheme

/** Horizontal breathing room around the label. */
private val BUTTON_PADDING = 4.dp

/**
 * A text button drawn as `[label]`, or `[label 3]` with a [count] above zero,
 * in the monospace face. It is accent-coloured when [isActive], dim when not
 * [enabled]. The brackets are decoration: screen readers hear the label and
 * the count, and whether the button is selected.
 */
@Composable
public fun BracketButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    isActive: Boolean = false,
    enabled: Boolean = true,
) {
    val shownCount = count?.takeIf { it > 0 }
    val spoken = if (shownCount == null) label else "$label $shownCount"
    Text(
        text = "[$spoken]",
        modifier =
            modifier
                .minimumInteractiveComponentSize()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = BUTTON_PADDING)
                .semantics {
                    contentDescription = spoken
                    selected = isActive
                },
        color = buttonColor(isActive = isActive, enabled = enabled),
        style = MaterialTheme.typography.labelLarge,
    )
}

/** Picks the text colour: dim when disabled, accent when active, foreground otherwise. */
@Composable
@ReadOnlyComposable
private fun buttonColor(
    isActive: Boolean,
    enabled: Boolean,
): Color =
    when {
        !enabled -> WiredTheme.colors.dim
        isActive -> WiredTheme.colors.accent
        else -> WiredTheme.colors.foreground
    }
