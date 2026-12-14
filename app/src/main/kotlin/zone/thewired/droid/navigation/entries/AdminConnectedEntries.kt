package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.connected.ConnectedStatusRoute
import zone.thewired.droid.navigation.AdminConnected
import zone.thewired.droid.navigation.Navigator

/** Registers the Connected status screen. */
internal fun EntryProviderScope<NavKey>.connectedStatusEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminConnected> { key ->
        ConnectedStatusRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.connected,
        )
    }
}
