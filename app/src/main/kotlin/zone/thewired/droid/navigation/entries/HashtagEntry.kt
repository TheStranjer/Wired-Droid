package zone.thewired.droid.navigation.entries

import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.feature.timeline.TimelineRoute
import zone.thewired.droid.navigation.Hashtag
import zone.thewired.droid.navigation.Navigator

/**
 * Registers the Hashtag destination: the timeline of one hashtag of `feature/timeline`, which opens
 * threads, profiles, media, the composer and other hashtags through [navigator]. Its view model comes
 * from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.hashtagEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Hashtag> { key ->
        TimelineRoute(
            account = key.account,
            kind = TimelineKind.Hashtag(name = key.name),
            navigation = timelineNavigation(navigator, key.account),
            viewModelFactory = factory,
        )
    }
}
