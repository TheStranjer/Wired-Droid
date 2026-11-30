package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.search.SearchRoute
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Search

/**
 * Registers the Search destination: the search of `feature/search`, which opens profiles, hashtags,
 * threads, media and the composer through [navigator]. Its view model comes from Hilt unless a
 * [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.searchEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Search> { key ->
        val title = stringResource(R.string.search_title)
        SearchRoute(
            account = key.account,
            navigation = searchNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
