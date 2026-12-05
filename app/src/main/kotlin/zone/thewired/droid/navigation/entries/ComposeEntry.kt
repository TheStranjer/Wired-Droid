package zone.thewired.droid.navigation.entries

import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelProvider
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import zone.thewired.droid.R
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.feature.compose.ComposeRoute
import zone.thewired.droid.feature.compose.ComposeStart
import zone.thewired.droid.navigation.Compose
import zone.thewired.droid.navigation.Drafts
import zone.thewired.droid.navigation.NavigationTracker
import zone.thewired.droid.navigation.Navigator

/** What the composer opened by this key starts from. */
internal fun Compose.toStart(): ComposeStart =
    ComposeStart(replyToId = replyToId, quoteId = quoteId, isDirect = isDirect, mention = mention, editId = editId)

/**
 * Registers the Compose destination: the composer of `feature/compose`, for a new post, a reply or a quote.
 * It goes back through [navigator] once the post was sent or the reader closes it; a sent post is handed
 * to [onPublished] with the account's `storageKey` first, and the words that confirm it to [onNotice] after.
 * A scheduled post is not published yet, so only its words are handed on.
 * Its view model comes from Hilt unless a [factory] is given; tests pass a factory of fakes.
 * [tracker] is told whether the draft is unsent and whether it is on its way.
 */
internal fun EntryProviderScope<NavKey>.composeEntry(
    navigator: Navigator,
    factory: ViewModelProvider.Factory?,
    onPublished: (account: String, post: Post) -> Unit,
    onNotice: (String) -> Unit,
    tracker: NavigationTracker = NavigationTracker(),
) {
    entry<Compose> { key ->
        val title = stringResource(R.string.compose_title)
        val tab = remember(navigator) { navigator.tabOf(key) }
        ComposeRoute(
            account = key.account,
            start = key.toStart(),
            onFinish = { post, confirmation ->
                post?.let { onPublished(key.account, it) }
                navigator.back()
                onNotice(confirmation)
            },
            onClose = navigator::back,
            modifier = Modifier.semantics { paneTitle = title },
            onOpenDrafts = { navigator.open(Drafts(account = key.account)) },
            viewModelFactory = factory,
            onWorkChange = { hasUnsentText, isSending ->
                tracker.report(tab = tab, key = key, isSendInFlight = isSending, hasUnsentText = hasUnsentText)
            },
        )
    }
}
