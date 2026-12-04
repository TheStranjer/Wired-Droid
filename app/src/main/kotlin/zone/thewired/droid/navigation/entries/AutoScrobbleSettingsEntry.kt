package zone.thewired.droid.navigation.entries

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleSettingsRoute
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleSettingsViewModel
import zone.thewired.droid.navigation.AutoScrobbleSettings

/** Registers the auto-scrobble settings; Hilt builds the view model unless [factory] is given (tests). */
internal fun EntryProviderScope<NavKey>.autoScrobbleSettingsEntry(factory: ViewModelProvider.Factory?) {
    entry<AutoScrobbleSettings> {
        val model =
            factory?.let { given -> viewModel<AutoScrobbleSettingsViewModel>(factory = given) } ?: hiltViewModel()
        AutoScrobbleSettingsRoute(viewModel = model)
    }
}
