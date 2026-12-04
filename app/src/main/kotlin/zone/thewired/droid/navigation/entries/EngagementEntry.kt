package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.thread.EngagementRoute
import zone.thewired.droid.navigation.Engagement
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile

/**
 * Registers the Engagement destination: who favourited, boosted, quoted or reacted to a post, from
 * `feature/thread`, which opens profiles through [navigator]. Its view model comes from Hilt unless a
 * [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.engagementEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Engagement> { key ->
        val title = stringResource(R.string.engagement_title)
        EngagementRoute(
            account = key.account,
            postId = key.postId,
            kind = key.kind,
            onOpenProfile = { accountId -> navigator.open(Profile(account = key.account, accountId = accountId)) },
            onBack = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
