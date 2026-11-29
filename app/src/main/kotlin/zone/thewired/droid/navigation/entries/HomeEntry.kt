package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.navigation.Home
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.shell.PlaceholderScreen

/**
 * Registers the Home destination. For now it shows a placeholder; a feature ticket replaces it
 * and renames [ignored] to `navigator` when it starts navigating.
 */
internal fun EntryProviderScope<NavKey>.homeEntry(ignored: Navigator) {
    entry<Home> { PlaceholderScreen(title = R.string.home_title) }
}
