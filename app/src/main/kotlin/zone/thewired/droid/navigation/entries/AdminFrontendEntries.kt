package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.frontends.FrontendsRoute
import zone.thewired.droid.navigation.AdminFrontends
import zone.thewired.droid.navigation.Navigator

/** Registers the frontends screen. */
internal fun EntryProviderScope<NavKey>.frontendEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminFrontends> { key ->
        FrontendsRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.frontends,
        )
    }
}
