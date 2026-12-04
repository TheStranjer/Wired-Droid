package zone.thewired.droid.navigation.entries

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.settings.SettingsRoute
import zone.thewired.droid.feature.settings.SettingsViewModel
import zone.thewired.droid.navigation.AutoScrobbleSettings
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Settings

/**
 * Registers the Settings destination: the settings screen of `feature/settings`. Its view model comes
 * from Hilt, inside the destination's own view model scope, unless a [factory] is given;
 * tests pass a factory of fakes. The auto-scrobble settings open through [navigator].
 */
internal fun EntryProviderScope<NavKey>.settingsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Settings> {
        val model = factory?.let { given -> viewModel<SettingsViewModel>(factory = given) } ?: hiltViewModel()
        SettingsRoute(
            viewModel = model,
            onOpenAutoScrobble = { navigator.open(AutoScrobbleSettings) },
            onBack = navigator::back,
        )
    }
}
