package zone.thewired.droid.navigation.entries

import zone.thewired.droid.feature.timeline.TimelineNavigation
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Lists
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Scrobble

/**
 * Where a timeline read as [account] sends the reader: the shared post destinations, the composer, the
 * scrobble form and the management of lists.
 */
internal fun timelineNavigation(
    navigator: Navigator,
    account: String,
): TimelineNavigation =
    TimelineNavigation(
        post = postNavigation(navigator, account),
        onCompose = { navigator.open(Compose(account = account)) },
        onScrobble = { navigator.open(Scrobble(account = account)) },
        onOpenLists = { navigator.open(Lists(account = account)) },
    )
