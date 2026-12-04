package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.scrobble.R
import zone.thewired.droid.feature.scrobble.ScrobbleRoute
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Scrobble

/**
 * Registers the Scrobble destination: the scrobble form of `feature/scrobble`. It goes back through
 * [navigator] once the listen was posted or the reader closes it. Its view model comes from Hilt unless
 * a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.scrobbleEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Scrobble> { key ->
        val title = stringResource(R.string.scrobble_header)
        ScrobbleRoute(
            account = key.account,
            link = key.link,
            onFinish = navigator::back,
            onClose = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
