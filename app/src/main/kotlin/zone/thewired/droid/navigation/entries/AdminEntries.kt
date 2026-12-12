package zone.thewired.droid.navigation.entries

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.AdminHomeRoute
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.feature.admin.AdminSections
import zone.thewired.droid.navigation.AdminHome
import zone.thewired.droid.navigation.Navigator

/** Where each admin section opens, given the account's `storageKey`; a section missing here is not built yet. */
internal val ADMIN_SECTION_DESTINATIONS: Map<AdminSection, (String) -> NavKey> = emptyMap()

/**
 * Registers the admin destinations: the admin home, which opens through [destinations] the sections the app has.
 * [handle] is the active account's handle, for the header; screens move through [navigator].
 */
internal fun EntryProviderScope<NavKey>.adminEntries(
    navigator: Navigator,
    handle: String?,
    destinations: Map<AdminSection, (String) -> NavKey> = ADMIN_SECTION_DESTINATIONS,
) {
    entry<AdminHome> { key ->
        AdminHomeRoute(
            account = handle,
            available = AdminSections(destinations.keys.toList()),
            onOpen = { section -> destinations[section]?.let { open -> navigator.open(open(key.account)) } },
            onBack = navigator::back,
        )
    }
}
