package zone.thewired.droid.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

/**
 * Moves around the app (decision 8): one back stack per tab in [stacks], the shown tab in [selected].
 * Features call this instead of touching the back stacks themselves.
 */
class Navigator(
    /** Each tab's back stack; its first entry is the tab's first screen and is never removed. */
    private val stacks: Map<Tab, MutableList<NavKey>>,
    /** The tab shown. */
    private val selected: MutableState<Tab>,
    /**
     * The index in the shown tab's back stack where the screens opened from the account menu begin; null
     * when none are open. Those screens belong to no tab: switching tabs removes them.
     */
    private val menuStart: MutableState<Int?>,
) {
    /** The tab shown. */
    val currentTab: Tab get() = selected.value

    /** Whether a screen opened from the account menu is open, so no tab reads as selected. */
    val isMenuOpen: Boolean get() = menuStart.value != null

    /** The tabs whose back stacks are shown, bottom first: Home, then the selected tab when it is another. */
    val visibleTabs: List<Tab> get() = listOf(Tab.Home, selected.value).distinct()

    /** The tabs this navigator has back stacks for. */
    val tabs: Set<Tab> get() = stacks.keys

    /** Every screen shown, bottom first: what the display draws. */
    val shown: List<NavKey> get() = visibleTabs.flatMap { stacks.getValue(it) }

    /** Each item: the tab tapped again while its first screen was shown. */
    private val reselected =
        MutableSharedFlow<Tab>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** For each tab, its items of [reselected], made once so collectors keep the same flow. */
    private val reselections: Map<Tab, Flow<Unit>> =
        Tab.entries.associateWith { tab -> reselected.filter { it == tab }.map { } }

    /** A navigator with one back stack, [backStack], as the Home tab: for the sign-in flow and tests. */
    constructor(backStack: MutableList<NavKey>) :
        this(
            stacks = mapOf(Tab.Home to backStack),
            selected = mutableStateOf(Tab.Home),
            menuStart = mutableStateOf(null),
        )

    /** The back stack of [tab]. */
    fun stack(tab: Tab): List<NavKey> = stacks.getValue(tab)

    /** A copy of every tab's back stack; reading it observes them all. */
    fun backStacks(): Map<Tab, List<NavKey>> = stacks.mapValues { it.value.toList() }

    /** The tab shown whose back stack holds [key], the selected one first; the selected one when none does. */
    fun tabOf(key: NavKey): Tab = visibleTabs.lastOrNull { key in stacks.getValue(it) } ?: currentTab

    /** Each item: [tab] was tapped again while its first screen was shown, so its list should go to the top. */
    fun reselections(tab: Tab): Flow<Unit> = reselections.getValue(tab)

    /** Shows [key] on top of the shown tab's screens. */
    fun open(key: NavKey) {
        stacks.getValue(selected.value).add(key)
    }

    /**
     * Shows [key], a screen of the account menu, on top of the shown tab's screens, in place of any menu
     * screens already open. It and what is opened above it belong to the menu, not to the tab.
     */
    fun openFromMenu(key: NavKey) {
        closeMenu()
        val stack = stacks.getValue(selected.value)
        menuStart.value = stack.size
        stack.add(key)
    }

    /** Goes back one screen in the shown tab; from a tab's first screen, back to Home. Home's first screen stays. */
    fun back() {
        val stack = stacks.getValue(selected.value)
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            selected.value != Tab.Home -> selected.value = Tab.Home
        }
        if (menuStart.value?.let { stacks.getValue(selected.value).size <= it } == true) menuStart.value = null
    }

    /**
     * Shows [tab] with its screens as they were left. Tapping the tab already shown goes back to its first
     * screen, or, when that is shown, asks its list to go to the top. With menu screens open, they are closed
     * and [tab] is shown as it was before them, even when it is the tab under them. A tab without a stack is
     * ignored.
     */
    fun switchTab(tab: Tab) {
        val stack = stacks[tab] ?: return
        when {
            isMenuOpen -> {
                closeMenu()
                selected.value = tab
            }

            tab != selected.value -> {
                selected.value = tab
            }

            stack.size > 1 -> {
                popToRoot(stack)
            }

            else -> {
                reselected.tryEmit(tab)
            }
        }
    }

    /**
     * Shows Home's first screen, closing what was opened above it and any menu screens; the other tabs keep
     * their own screens.
     */
    fun showHomeRoot() {
        closeMenu()
        stacks[Tab.Home]?.let(::popToRoot)
        selected.value = Tab.Home
    }

    /** Removes the screens opened from the account menu, and those above them; does nothing without any. */
    private fun closeMenu() {
        val start = menuStart.value ?: return
        val stack = stacks.getValue(selected.value)
        while (stack.size > start) stack.removeAt(stack.lastIndex)
        menuStart.value = null
    }

    /** Removes every screen of [stack] above its first one. */
    private fun popToRoot(stack: MutableList<NavKey>) {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
}
