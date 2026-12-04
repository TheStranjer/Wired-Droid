package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.feature.timeline.TimelineRoute
import zone.thewired.droid.navigation.Bookmarks
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Bookmarks destination: the account's bookmarked posts, shown by `feature/timeline`,
 * which opens threads, profiles, media, the composer and hashtags through [navigator]. Its view model
 * comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.bookmarksEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Bookmarks> { key ->
        val title = stringResource(R.string.bookmarks_title)
        TimelineRoute(
            account = key.account,
            kind = TimelineKind.Bookmarks,
            navigation = timelineNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
