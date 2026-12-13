package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.relays.RelaysRoute
import zone.thewired.droid.navigation.AdminRelays
import zone.thewired.droid.navigation.Navigator

/** Registers the relays screen. */
internal fun EntryProviderScope<NavKey>.relayEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminRelays> { key ->
        RelaysRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.relays,
        )
    }
}
