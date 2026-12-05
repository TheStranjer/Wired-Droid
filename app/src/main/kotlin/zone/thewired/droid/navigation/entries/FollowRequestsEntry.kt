package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.feature.notifications.FollowRequestsRoute
import zone.thewired.droid.feature.notifications.R
import zone.thewired.droid.navigation.FollowRequests
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the FollowRequests destination: the accounts waiting for an answer, from `feature/notifications`,
 * which open profiles through [navigator]. Its view model comes from Hilt unless a [factory] is given; tests pass a
 * factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.followRequestsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<FollowRequests> { key ->
        val title = stringResource(R.string.follow_requests_title)
        FollowRequestsRoute(
            account = key.account,
            navigation = postNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
