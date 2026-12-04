package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.profile.ListenHistoryRoute
import zone.thewired.droid.feature.profile.R
import zone.thewired.droid.navigation.ListenHistory
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the ListenHistory destination: every listen of one profile, from `feature/profile`; its back
 * button goes back through [navigator]. Its view model comes from Hilt unless a [factory] is given; tests pass
 * a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.listenHistoryEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<ListenHistory> { key ->
        val title = stringResource(R.string.listen_history_title)
        ListenHistoryRoute(
            account = key.account,
            accountId = key.accountId,
            onBack = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
