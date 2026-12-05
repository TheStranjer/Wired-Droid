package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.notifications.NotificationsRoute
import zone.thewired.droid.navigation.FollowRequests
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Notifications

/**
 * Registers the Notifications destination: the account's notifications of `feature/notifications`,
 * which open threads, profiles, media, the composer, hashtags and the waiting follow requests through
 * [navigator]. Its view model comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.notificationsEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Notifications> { key ->
        val title = stringResource(R.string.notifications_title)
        NotificationsRoute(
            account = key.account,
            navigation = postNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
            onOpenFollowRequests = { navigator.open(FollowRequests(account = key.account)) },
        )
    }
}
