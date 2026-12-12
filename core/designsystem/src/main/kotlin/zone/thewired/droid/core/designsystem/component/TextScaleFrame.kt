package zone.thewired.droid.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Draws [content] with its text [scale] times the system's size: `sp` grows or shrinks while `dp` stays, by
 * giving [content] a [LocalDensity] whose font scale is the surrounding one times [scale]. When [snapScale] is
 * given, two fingers pinched anywhere over it change the size live, each value passed through [snapScale],
 * with a readout at the top; when they lift, the last value goes to [onPinchEnd]. One finger is never
 * affected. A null [snapScale] turns the pinch off, for screens where a pinch means something else.
 */
@Composable
public fun TextScaleFrame(
    scale: Float,
    modifier: Modifier = Modifier,
    snapScale: ((Float) -> Float)? = null,
    onPinchEnd: (Float) -> Unit = {},
    content: @Composable () -> Unit,
) {
    var live by remember { mutableStateOf<Float?>(null) }
    var isPinching by remember { mutableStateOf(false) }
    // A new stored size replaces whatever the last pinch showed.
    SideEffect(key1 = scale) { live = null }
    val shown = live ?: scale
    val currentShown by rememberUpdatedState(shown)
    val currentEnd by rememberUpdatedState(onPinchEnd)
    val pinch =
        snapScale?.let { snap ->
            Modifier.pinchToScale(
                startScale = { currentShown },
                snap = snap,
                onScale = { pinched ->
                    live = pinched
                    isPinching = true
                },
                onEnd = { last ->
                    isPinching = false
                    currentEnd(last)
                },
            )
        } ?: Modifier
    val outer = LocalDensity.current
    val scaled = remember(outer, shown) { Density(density = outer.density, fontScale = outer.fontScale * shown) }
    // The box keeps the outer density: a pointer input whose density changes restarts, which would drop the
    // pinch at its first new size.
    Box(modifier = modifier.then(pinch)) {
        CompositionLocalProvider(LocalDensity provides scaled) {
            content()
            if (isPinching) TextScaleReadout(scale = shown, modifier = Modifier.align(Alignment.TopCenter))
        }
    }
}
