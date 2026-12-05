package zone.thewired.droid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import zone.thewired.droid.core.designsystem.overlay.OpenOverlays

/** Keeps [tracker] told where [navigator] is and whether an overlay is open, for as long as it is shown. */
@Composable
internal fun NavigationTrackingEffect(
    navigator: Navigator,
    tracker: NavigationTracker,
) {
    LaunchedEffect(navigator, tracker) {
        snapshotFlow { navigator.currentTab to navigator.backStacks() }
            .collect { (tab, stacks) -> tracker.navigated(selectedTab = tab, stacks = stacks) }
    }
    LaunchedEffect(tracker) {
        snapshotFlow { OpenOverlays.isAnyOpen }.collect { tracker.overlaysChanged(it) }
    }
}
