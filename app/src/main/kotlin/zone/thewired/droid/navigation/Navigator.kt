package zone.thewired.droid.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Moves around the app by changing [backStack]. Features call this instead
 * of touching the back stack themselves.
 */
class Navigator(
    /** The back stack the app displays; its first entry is the root. */
    private val backStack: MutableList<NavKey>,
) {
    /** Shows [key] on top of what is shown now. */
    fun open(key: NavKey) {
        backStack.add(key)
    }

    /** Goes back one screen. The root stays: there is nowhere to go back to from it. */
    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Replaces everything above the root with [key]; the root itself stays when [key] is the root. */
    fun switchTab(key: NavKey) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (backStack.firstOrNull() != key) backStack.add(key)
    }
}
