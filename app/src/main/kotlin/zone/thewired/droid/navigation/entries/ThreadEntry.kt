package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.thread.ThreadRoute
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Thread

/**
 * Registers the Thread destination: the conversation around a post, from `feature/thread`, which
 * opens other threads, profiles, media, the composer and hashtags through [navigator]. Its view
 * model comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 */
internal fun EntryProviderScope<NavKey>.threadEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
) {
    entry<Thread> { key ->
        val title = stringResource(R.string.thread_title)
        ThreadRoute(
            account = key.account,
            postId = key.postId,
            navigation = postNavigation(navigator, key.account),
            onBack = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}
