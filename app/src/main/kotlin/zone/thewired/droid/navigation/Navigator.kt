package zone.thewired.droid.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey

/**
 * Moves around the app (decision 8): one back stack per tab in [stacks], the shown tab in [selected].
 * Features call this instead of touching the back stacks themselves.
 */
class Navigator(
    /** Each tab's back stack; its first entry is the tab's first screen and is never removed. */
    private val stacks: Map<Tab, MutableList<NavKey>>,
    /** The tab shown. */
    private val selected: MutableState<Tab>,
) {
    /** The tab shown. */
    val currentTab: Tab get() = selected.value

    /** The tabs whose back stacks are shown, bottom first: Home, then the selected tab when it is another. */
    val visibleTabs: List<Tab> get() = listOf(Tab.Home, selected.value).distinct()

    /** The tabs this navigator has back stacks for. */
    val tabs: Set<Tab> get() = stacks.keys

    /** Every screen shown, bottom first: what the display draws. */
    val shown: List<NavKey> get() = visibleTabs.flatMap { stacks.getValue(it) }

    /** A navigator with one back stack, [backStack], as the Home tab: for the sign-in flow and tests. */
    constructor(backStack: MutableList<NavKey>) :
        this(stacks = mapOf(Tab.Home to backStack), selected = mutableStateOf(Tab.Home))

    /** The back stack of [tab]. */
    fun stack(tab: Tab): List<NavKey> = stacks.getValue(tab)

    /** Shows [key] on top of the shown tab's screens. */
    fun open(key: NavKey) {
        stacks.getValue(selected.value).add(key)
    }

    /** Goes back one screen in the shown tab; from a tab's first screen, back to Home. Home's first screen stays. */
    fun back() {
        val stack = stacks.getValue(selected.value)
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            selected.value != Tab.Home -> selected.value = Tab.Home
        }
    }

    /** Shows [tab] with its screens as they were left; a tab this navigator has no stack for is ignored. */
    fun switchTab(tab: Tab) {
        if (tab in stacks) selected.value = tab
    }
}
