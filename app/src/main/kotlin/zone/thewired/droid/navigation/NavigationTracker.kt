package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What one screen has going on. */
private data class ScreenWork(
    /** Whether it holds something written and not sent. */
    val hasUnsentText: Boolean,
    /** Whether it is sending or uploading. */
    val isSendInFlight: Boolean,
)

/**
 * Keeps the current [NavigationSnapshot]: the navigation tells it where the reader is, and the screens that
 * write tell it what they have going on. A screen counts only while its key is in its tab's back stack, shown
 * or not, so a popped screen needs no goodbye. Called on the main thread only.
 */
class NavigationTracker {
    /** What each screen last reported, by its tab and key. */
    private val work = mutableMapOf<Pair<Tab, NavKey>, ScreenWork>()

    /** The snapshot as it changes. */
    private val mutableSnapshot =
        MutableStateFlow(
            NavigationSnapshot(
                selectedTab = Tab.Home,
                stacks = emptyMap(),
                isDialogOpen = false,
                hasUnsentText = false,
                isSendInFlight = false,
            ),
        )

    /** Where the reader is now; before the navigation is shown, nowhere, which counts as in the middle. */
    val snapshot: StateFlow<NavigationSnapshot> = mutableSnapshot.asStateFlow()

    /** Records that [selectedTab] is shown and the tabs' back stacks are [stacks]. */
    fun navigated(
        selectedTab: Tab,
        stacks: Map<Tab, List<NavKey>>,
    ) {
        publish(mutableSnapshot.value.copy(selectedTab = selectedTab, stacks = stacks))
    }

    /** Records whether an overlay is open. */
    fun overlaysChanged(isAnyOpen: Boolean) {
        publish(mutableSnapshot.value.copy(isDialogOpen = isAnyOpen))
    }

    /** Records what the screen [key] of [tab] has going on. */
    fun report(
        tab: Tab,
        key: NavKey,
        isSendInFlight: Boolean,
        hasUnsentText: Boolean = false,
    ) {
        work[tab to key] = ScreenWork(hasUnsentText = hasUnsentText, isSendInFlight = isSendInFlight)
        publish(mutableSnapshot.value)
    }

    /** Publishes [next] with the work of the screens that are in its back stacks. */
    private fun publish(next: NavigationSnapshot) {
        val live = work.filterKeys { (tab, key) -> key in next.stacks[tab].orEmpty() }.values
        mutableSnapshot.value =
            next.copy(
                hasUnsentText = live.any { it.hasUnsentText },
                isSendInFlight = live.any { it.isSendInFlight },
            )
    }
}
