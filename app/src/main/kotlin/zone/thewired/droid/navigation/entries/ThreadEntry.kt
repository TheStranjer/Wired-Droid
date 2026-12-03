package zone.thewired.droid.navigation.entries

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.feature.thread.ThreadNavigation
import zone.thewired.droid.feature.thread.ThreadRoute
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Engagement
import zone.thewired.droid.navigation.Hashtag
import zone.thewired.droid.navigation.Media
import zone.thewired.droid.navigation.Navigator
import zone.thewired.droid.navigation.Profile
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
            navigation = threadNavigation(navigator, key.account),
            modifier = Modifier.semantics { paneTitle = title },
            viewModelFactory = factory,
        )
    }
}

/** Where a thread read as [account] sends the reader: each callback opens a destination through [navigator]. */
internal fun threadNavigation(
    navigator: Navigator,
    account: String,
): ThreadNavigation =
    ThreadNavigation(
        onOpenThread = { postId -> navigator.open(Thread(account = account, postId = postId)) },
        onOpenProfile = { accountId -> navigator.open(Profile(account = account, accountId = accountId)) },
        onOpenMedia = { postId, index -> navigator.open(Media(account = account, postId = postId, index = index)) },
        onReply = { postId -> navigator.open(Compose(account = account, replyToId = postId)) },
        onQuote = { postId -> navigator.open(Compose(account = account, quoteId = postId)) },
        onOpenEngagement = { postId, kind ->
            navigator.open(Engagement(account = account, postId = postId, kind = kind))
        },
        onOpenHashtag = { name -> navigator.open(Hashtag(account = account, name = name)) },
    )
