package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The timeline [kind] of the account whose `storageKey` is [account], wired to its view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and names what went wrong.
 * It refreshes on its own when the view model asks and the reader is at the top, and forgets the count
 * of new posts whenever the list refreshes. The view model comes from Hilt, with [account] and [kind] as its arguments, unless [viewModelFactory]
 * is given; tests pass a factory of fakes.
 */
@Composable
public fun TimelineRoute(
    account: String,
    kind: TimelineKind,
    navigation: TimelineNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: TimelineViewModel.Factory -> factory.create(account, kind) }
    val given = viewModelFactory?.let { viewModel<TimelineViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val shownKind by viewModel.kind.collectAsStateWithLifecycle()
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val newCount by viewModel.newCount.collectAsStateWithLifecycle()
    val isScrobbleAvailable by viewModel.hasScrobbles.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    PostEventEffect(events = viewModel.events, navigation = navigation.post, snackbar = snackbar)
    LaunchedEffect(viewModel) {
        viewModel.refreshRequests.collect {
            posts.refresh()
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.autoRefreshes.collect { if (listState.firstVisibleItemIndex == 0) posts.refresh() }
    }
    LaunchedEffect(posts) {
        snapshotFlow { posts.loadState.refresh is LoadState.Loading }
            .distinctUntilChanged()
            .collect { isLoading -> if (isLoading) viewModel.onRefreshStarted() }
    }
    TimelineScreen(
        kind = shownKind,
        posts = posts,
        now = rememberNow(),
        actions =
            TimelineActions(
                onSelectKind = viewModel::selectKind,
                onRefresh = posts::refresh,
                onAction = viewModel::onPostAction,
                onCompose = navigation.onCompose,
                onShowNew = viewModel::showNew,
                onScrobble = navigation.onScrobble,
            ),
        snackbar = snackbar,
        modifier = modifier,
        newCount = newCount,
        listState = listState,
        isScrobbleAvailable = isScrobbleAvailable,
    )
}
