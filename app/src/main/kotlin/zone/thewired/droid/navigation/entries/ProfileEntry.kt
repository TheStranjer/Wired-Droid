package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.profile.ProfileRoute
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile

/**
 * Registers the Profile destination: the profile of one account of `feature/profile`, which opens
 * threads, other profiles, media, the composer and hashtags through [navigator]. Its view model comes
 * from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.profileEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Profile> { key ->
        val title = stringResource(R.string.profile_title)
        ProfileRoute(
            account = key.account,
            accountId = key.accountId,
            navigation = profileNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
