package zone.thewired.droid.navigation.entries

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.ui.account.LocalAccountCapabilities
import zone.thewired.droid.feature.settings.SettingsRoute
import zone.thewired.droid.feature.settings.SettingsViewModel
import zone.thewired.droid.navigation.Accounts
import zone.thewired.droid.navigation.AdminHome
import zone.thewired.droid.navigation.AutoScrobbleSettings
import zone.thewired.droid.navigation.ConnectedWeights
import zone.thewired.droid.navigation.Filters
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Settings

/**
 * Registers the Settings destination: the settings screen of `feature/settings`. Its view model comes
 * from Hilt, inside the destination's own view model scope, unless a [factory] is given;
 * tests pass a factory of fakes. The auto-scrobble settings, the accounts screen, the content filters and the
 * admin panel open through [navigator].
 * [activeAccount] is the `storageKey` of the active account, whose filters and admin panel the settings open; null
 * hides those buttons. The Connected weights button shows only when the active account's server has a Connected
 * timeline.
 */
internal fun EntryProviderScope<NavKey>.settingsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    activeAccount: String? = null,
) {
    entry<Settings> {
        val model = factory?.let { given -> viewModel<SettingsViewModel>(factory = given) } ?: hiltViewModel()
        SettingsRoute(
            viewModel = model,
            onOpenAutoScrobble = { navigator.open(AutoScrobbleSettings) },
            onOpenAccounts = { navigator.open(Accounts) },
            onBack = navigator::back,
            onOpenFilters =
                activeAccount?.let { account ->
                    { navigator.open(Filters(account = account)) }
                },
            onOpenConnectedTimeline =
                activeAccount
                    ?.takeIf { LocalAccountCapabilities.current.has(Capability.ConnectedTimeline) }
                    ?.let { account -> { navigator.open(ConnectedWeights(account = account)) } },
            onOpenAdmin =
                activeAccount?.let { account ->
                    { navigator.open(AdminHome(account = account)) }
                },
        )
    }
}
