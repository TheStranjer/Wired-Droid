package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Draws [content] with its text [scale] times the system's size: `sp` grows or shrinks while `dp` stays,
 * by giving [content] a [LocalDensity] whose font scale is the surrounding one times [scale].
 */
@Composable
public fun TextScaleFrame(
    scale: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val outer = LocalDensity.current
    val scaled = remember(outer, scale) { Density(density = outer.density, fontScale = outer.fontScale * scale) }
    CompositionLocalProvider(LocalDensity provides scaled) {
        Box(modifier = modifier) { content() }
    }
}
