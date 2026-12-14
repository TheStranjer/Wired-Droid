package zone.thewired.droid.navigation.entries

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.admin.AdminHomeRoute
import zone.thewired.droid.feature.admin.AdminSection
import zone.thewired.droid.feature.admin.AdminSections
import zone.thewired.droid.feature.admin.config.ConfigRoute
import zone.thewired.droid.feature.admin.reports.ReportRoute
import zone.thewired.droid.feature.admin.reports.ReportsRoute
import zone.thewired.droid.feature.admin.users.UserRoute
import zone.thewired.droid.feature.admin.users.UsersRoute
import zone.thewired.droid.navigation.AdminAnnouncements
import zone.thewired.droid.navigation.AdminConfig
import zone.thewired.droid.navigation.AdminConnected
import zone.thewired.droid.navigation.AdminEmojiPacks
import zone.thewired.droid.navigation.AdminFrontends
import zone.thewired.droid.navigation.AdminHome
import zone.thewired.droid.navigation.AdminModerationLog
import zone.thewired.droid.navigation.AdminRelays
import zone.thewired.droid.navigation.AdminReportPage
import zone.thewired.droid.navigation.AdminReports
import zone.thewired.droid.navigation.AdminStats
import zone.thewired.droid.navigation.AdminUserPage
import zone.thewired.droid.navigation.AdminUsers
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile
import zone.thewired.droid.signin.BrowserLauncher

/** Where each admin section opens, given the account's `storageKey`; a section missing here is not built yet. */
internal val ADMIN_SECTION_DESTINATIONS: Map<AdminSection, (String) -> NavKey> =
    mapOf(
        AdminSection.Reports to { account -> AdminReports(account = account) },
        AdminSection.Users to { account -> AdminUsers(account = account) },
        AdminSection.Config to { account -> AdminConfig(account = account) },
        AdminSection.EmojiPacks to { account -> AdminEmojiPacks(account = account) },
        AdminSection.Announcements to { account -> AdminAnnouncements(account = account) },
        AdminSection.Frontends to { account -> AdminFrontends(account = account) },
        AdminSection.Relays to { account -> AdminRelays(account = account) },
        AdminSection.Stats to { account -> AdminStats(account = account) },
        AdminSection.ModerationLog to { account -> AdminModerationLog(account = account) },
        AdminSection.Connected to { account -> AdminConnected(account = account) },
    )

/** View model factories of the admin screens, for tests; null lets Hilt build the view model. */
internal data class AdminFactories(
    /** Builds the admin home's view model. */
    val home: ViewModelProvider.Factory? = null,
    /** Builds the reports list's view model. */
    val reports: ViewModelProvider.Factory? = null,
    /** Builds a report's view model. */
    val report: ViewModelProvider.Factory? = null,
    /** Builds the users list's view model. */
    val users: ViewModelProvider.Factory? = null,
    /** Builds an account page's view model. */
    val user: ViewModelProvider.Factory? = null,
    /** Builds the config screen's view model. */
    val config: ViewModelProvider.Factory? = null,
    /** Builds the emoji packs list's view model. */
    val emojiPacks: ViewModelProvider.Factory? = null,
    /** Builds an emoji pack's view model. */
    val emojiPack: ViewModelProvider.Factory? = null,
    /** Builds the get-packs screen's view model. */
    val emojiRemote: ViewModelProvider.Factory? = null,
    /** Builds the announcements list's view model. */
    val announcements: ViewModelProvider.Factory? = null,
    /** Builds the announcement editor's view model. */
    val announcement: ViewModelProvider.Factory? = null,
    /** Builds the frontends screen's view model. */
    val frontends: ViewModelProvider.Factory? = null,
    /** Builds the relays screen's view model. */
    val relays: ViewModelProvider.Factory? = null,
    /** Builds the stats screen's view model. */
    val stats: ViewModelProvider.Factory? = null,
    /** Builds the moderation log screen's view model. */
    val moderationLog: ViewModelProvider.Factory? = null,
    /** Builds the Connected status screen's view model. */
    val connected: ViewModelProvider.Factory? = null,
)

/**
 * Registers the admin destinations: the admin home, which opens through [destinations] the sections the app has,
 * and each section's screens, whose view models [factories] builds. [handle] is the active account's handle, for
 * the header; screens move through [navigator]. The home's admin sign-in opens through [browserLauncher].
 */
internal fun EntryProviderScope<NavKey>.adminEntries(
    navigator: Navigator,
    handle: String?,
    browserLauncher: BrowserLauncher,
    factories: AdminFactories = AdminFactories(),
    destinations: Map<AdminSection, (String) -> NavKey> = ADMIN_SECTION_DESTINATIONS,
) {
    homeEntry(
        navigator = navigator,
        handle = handle,
        browserLauncher = browserLauncher,
        factory = factories.home,
        destinations = destinations,
    )
    reportEntries(navigator, handle, factories)
    userEntries(navigator, handle, factories)
    configEntries(navigator, handle, factories)
    emojiEntries(navigator = navigator, handle = handle, factories = factories)
    announcementEntries(navigator = navigator, handle = handle, factories = factories)
    frontendEntries(navigator = navigator, handle = handle, factories = factories)
    relayEntries(navigator = navigator, handle = handle, factories = factories)
    statsEntries(navigator = navigator, handle = handle, factories = factories)
    moderationLogEntries(navigator = navigator, handle = handle, factories = factories)
    connectedStatusEntries(navigator = navigator, handle = handle, factories = factories)
}

/**
 * Registers the admin home, which offers the sections of [destinations] and opens them through [navigator], and
 * whose admin sign-in opens through [browserLauncher].
 */
private fun EntryProviderScope<NavKey>.homeEntry(
    navigator: Navigator,
    handle: String?,
    browserLauncher: BrowserLauncher,
    factory: ViewModelProvider.Factory?,
    destinations: Map<AdminSection, (String) -> NavKey>,
) {
    entry<AdminHome> { key ->
        val context = LocalContext.current
        AdminHomeRoute(
            account = handle,
            available = AdminSections(destinations.keys.toList()),
            onOpen = { section -> destinations[section]?.let { open -> navigator.open(open(key.account)) } },
            onBack = navigator::back,
            onOpenBrowser = { url -> browserLauncher.open(context, url) },
            viewModelFactory = factory,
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
            onOpenUser = { id -> navigator.open(AdminUserPage(account = key.account, userId = id)) },
            viewModelFactory = factories.report,
        )
    }
}

/**
 * Registers the users list and the account page it opens through [navigator]; the page opens the account's public
 * profile, which takes the same id.
 */
private fun EntryProviderScope<NavKey>.userEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminUsers> { key ->
        UsersRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            onOpenUser = { id -> navigator.open(AdminUserPage(account = key.account, userId = id)) },
            viewModelFactory = factories.users,
        )
    }
    entry<AdminUserPage> { key ->
        UserRoute(
            account = key.account,
            userId = key.userId,
            handle = handle,
            onBack = navigator::back,
            onOpenProfile = { id -> navigator.open(Profile(account = key.account, accountId = id)) },
            viewModelFactory = factories.user,
        )
    }
}

/** Registers the config screen. */
private fun EntryProviderScope<NavKey>.configEntries(
    navigator: Navigator,
    handle: String?,
    factories: AdminFactories,
) {
    entry<AdminConfig> { key ->
        ConfigRoute(
            account = key.account,
            handle = handle,
            onBack = navigator::back,
            viewModelFactory = factories.config,
            isOpenedOnConnected = key.isOpenedOnConnected,
        )
    }
}
