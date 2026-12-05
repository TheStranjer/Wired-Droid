package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.profile.FollowListRoute
import zone.thewired.droid.navigation.FollowList
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile

/**
 * Registers the FollowList destination: the followers or the follows of an account, from
 * `feature/profile`; a tapped account opens its profile through [navigator]. Its view model comes from
 * Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.followListEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<FollowList> { key ->
        val title = stringResource(R.string.follow_list_title)
        FollowListRoute(
            account = key.account,
            accountId = key.accountId,
            kind = key.kind,
            onOpenProfile = { id -> navigator.open(Profile(account = key.account, accountId = id)) },
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
