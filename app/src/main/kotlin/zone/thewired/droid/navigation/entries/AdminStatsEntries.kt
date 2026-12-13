package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.stats.StatsRoute
import zone.thewired.droid.navigation.AdminStats
import zone.thewired.droid.navigation.Navigator

/** Registers the stats screen. */
internal fun EntryProviderScope<NavKey>.statsEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminStats> { key ->
        StatsRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.stats,
        )
    }
}
