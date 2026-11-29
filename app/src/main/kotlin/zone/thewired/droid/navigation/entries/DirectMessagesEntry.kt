package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.navigation.DirectMessages
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.shell.PlaceholderScreen

/**
 * Registers the DirectMessages destination. For now it shows a placeholder; a feature ticket replaces it
 * and renames [ignored] to `navigator` when it starts navigating.
 */
internal fun EntryProviderScope<NavKey>.directMessagesEntry(ignored: Navigator) {
    entry<DirectMessages> { PlaceholderScreen(title = R.string.messages_title) }
}
