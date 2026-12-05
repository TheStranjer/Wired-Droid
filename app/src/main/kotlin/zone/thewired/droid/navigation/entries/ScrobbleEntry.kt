package zone.thewired.droid.navigation.entries

import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleOffer
import zone.thewired.droid.feature.autoscrobble.AutoScrobbleOfferViewModel
import zone.thewired.droid.feature.scrobble.R
import zone.thewired.droid.feature.scrobble.ScrobbleRoute
import zone.thewired.droid.navigation.AutoScrobbleSettings
import zone.thewired.droid.navigation.NavigationTracker
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Scrobble

/**
 * Registers the Scrobble destination: the scrobble form of `feature/scrobble`, with the auto-scrobble offer
 * over it while the reader hasn't decided. It goes back through [navigator] once the listen was posted or the
 * reader closes it. The view models come from Hilt unless a [factory] (the form's) or an [offerFactory] (the
 * offer's) is given; tests pass factories of fakes. [accountHandle] is the active account's handle.
 * [tracker] is told whether the listen is on its way.
 */
internal fun EntryProviderScope<NavKey>.scrobbleEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    offerFactory: ViewModelProvider.Factory?,
    accountHandle: String?,
    tracker: NavigationTracker = NavigationTracker(),
) {
    entry<Scrobble> { key ->
        val title = stringResource(R.string.scrobble_header)
        val tab = remember(navigator) { navigator.tabOf(key) }
        ScrobbleRoute(
            account = key.account,
            link = key.link,
            onFinish = navigator::back,
            onClose = navigator::back,
            accountHandle = accountHandle,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
            onSendingChange = { tracker.report(tab = tab, key = key, isSendInFlight = it) },
        )
        val offerModel =
            offerFactory?.let { given -> viewModel<AutoScrobbleOfferViewModel>(factory = given) } ?: hiltViewModel()
        AutoScrobbleOffer(onOpenSettings = { navigator.open(AutoScrobbleSettings) }, viewModel = offerModel)
    }
}
