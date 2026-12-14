package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.admin.connected.ConnectedStatusRoute
import zone.thewired.droid.navigation.AdminConfig
import zone.thewired.droid.navigation.AdminConnected
import zone.thewired.droid.navigation.Navigator

/** Registers the Connected status screen, which opens the config on its connected tab for who may see the config. */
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
            onChangeSettings =
                { navigator.open(AdminConfig(account = key.account, isOpenedOnConnected = true)) }
                    .takeIf { LocalAccountCapabilities.current.has(Capability.AdminConfig) },
        )
    }
}
