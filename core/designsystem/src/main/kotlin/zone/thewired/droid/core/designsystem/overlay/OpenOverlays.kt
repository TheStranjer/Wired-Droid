package zone.thewired.droid.core.designsystem.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * Counts the dialogs, bottom sheets and menus shown right now, so the app can tell whether one is open without
 * knowing which. Each says so with [OverlayPresence]. The count is Compose state, so it can be observed.
 */
public object OpenOverlays {
    /** How many overlays are in the composition. */
    private var count by mutableIntStateOf(0)

    /** Whether any overlay is shown. */
    public val isAnyOpen: Boolean get() = count > 0

    /** Counts one more overlay. */
    internal fun add() {
        count++
    }

    /** Counts one overlay fewer. */
    internal fun remove() {
        count--
    }
}

/**
 * Counts one open overlay in [OpenOverlays] for as long as it stays in the composition. Call it from a dialog or
 * a sheet, and beside a menu while the menu is open. It draws nothing.
 */
@Composable
public fun OverlayPresence() {
    DisposableEffect(Unit) {
        OpenOverlays.add()
        onDispose { OpenOverlays.remove() }
    }
}
