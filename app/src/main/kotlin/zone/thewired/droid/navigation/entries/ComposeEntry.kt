package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.shell.PlaceholderScreen

/**
 * Registers the Compose destination. For now it shows a placeholder; a feature ticket replaces it
 * and renames [ignored] to `navigator` when it starts navigating.
 */
internal fun EntryProviderScope<NavKey>.composeEntry(ignored: Navigator) {
    entry<Compose> { PlaceholderScreen(title = R.string.compose_title) }
}
