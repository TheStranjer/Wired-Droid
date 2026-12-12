package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.settings.connected.ConnectedWeightsRoute
import zone.thewired.droid.navigation.ConnectedWeights
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the ConnectedWeights destination: an account's Connected timeline weights, from `feature/settings`.
 * [handle] is the active account's handle, for the header. Hilt builds the view model unless a [factory] is given;
 * tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.connectedWeightsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    handle: String?,
) {
    entry<ConnectedWeights> { key ->
        ConnectedWeightsRoute(
            account = key.account,
            onBack = navigator::back,
            viewModelFactory = factory,
            handle = handle,
        )
    }
}
