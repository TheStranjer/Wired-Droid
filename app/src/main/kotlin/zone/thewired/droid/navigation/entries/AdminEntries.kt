package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.AdminHomeRoute
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.feature.admin.AdminSections
import zone.thewired.droid.feature.admin.reports.ReportRoute
import zone.thewired.droid.feature.admin.reports.ReportsRoute
import zone.thewired.droid.navigation.AdminHome
import zone.thewired.droid.navigation.AdminReportPage
import zone.thewired.droid.navigation.AdminReports
import zone.thewired.droid.navigation.Navigator

/** Where each admin section opens, given the account's `storageKey`; a section missing here is not built yet. */
internal val ADMIN_SECTION_DESTINATIONS: Map<AdminSection, (String) -> NavKey> =
    mapOf(AdminSection.Reports to { account -> AdminReports(account = account) })

/** View model factories of the admin screens, for tests; null lets Hilt build the view model. */
internal data class AdminFactories(
    /** Builds the reports list's view model. */
    val reports: ViewModelProvider.Factory? = null,
    /** Builds a report's view model. */
    val report: ViewModelProvider.Factory? = null,
)

/**
 * Registers the admin destinations: the admin home, which opens through [destinations] the sections the app has,
 * and each section's screens, whose view models [factories] builds. [handle] is the active account's handle, for
 * the header; screens move through [navigator].
 */
internal fun EntryProviderScope<NavKey>.adminEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories = AdminFactories(),
    destinations: Map<AdminSection, (String) -> NavKey> = ADMIN_SECTION_DESTINATIONS,
) {
    homeEntry(navigator, handle, destinations)
    reportEntries(navigator, handle, factories)
}

/** Registers the admin home, which offers the sections of [destinations] and opens them through [navigator]. */
private fun EntryProviderScope<NavKey>.homeEntry(
    navigator: Navigator,
    handle: String?,
    destinations: Map<AdminSection, (String) -> NavKey>,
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

/** Registers the reports list and the report screen it opens through [navigator]. */
private fun EntryProviderScope<NavKey>.reportEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminReports> { key ->
        ReportsRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            onOpenReport = { id -> navigator.open(AdminReportPage(account = key.account, reportId = id)) },
            viewModelFactory = factories.reports,
        )
    }
    entry<AdminReportPage> { key ->
        ReportRoute(
            account = key.account,
            reportId = key.reportId,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.report,
        )
    }
}
