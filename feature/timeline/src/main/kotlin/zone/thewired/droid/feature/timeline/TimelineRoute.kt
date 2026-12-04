package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The timeline [kind] of the account whose `storageKey` is [account], wired to its view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and names what went wrong.
 * It refreshes on its own when the view model asks and the reader is at the top, and forgets the count
 * of new posts whenever the list refreshes. The timeline shown (home, local or federated) is kept in
 * saved state and survives the process being killed; switching starts the new one at the top. The view
 * model comes from Hilt, with [account] and the shown kind as its arguments, unless [viewModelFactory]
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
    var savedKind by rememberSaveable(stateSaver = timelineKindSaver) { mutableStateOf(kind) }
    val create = { factory: TimelineViewModel.Factory -> factory.create(account, savedKind) }
    val given = viewModelFactory?.let { viewModel<TimelineViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val shownKind by viewModel.kind.collectAsStateWithLifecycle()
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val newCount by viewModel.newCount.collectAsStateWithLifecycle()
    val isScrobbleAvailable by viewModel.hasScrobbles.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    PostEventEffect(events = viewModel.events, navigation = navigation.post, snackbar = snackbar)
    viewModel.RefreshEffects(posts = posts, listState = listState)
    LaunchedEffect(shownKind) {
        if (shownKind != savedKind) {
            listState.scrollToItem(0)
            savedKind = shownKind
        }
    }
    // A switch is not held back: scrolling to the top waits until the list has been laid out.
    val isAwaitingPosts = posts.itemCount == 0 && shownKind == savedKind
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
        listState = rememberLaidOutState(listState = listState, isAwaitingPosts = isAwaitingPosts),
        isScrobbleAvailable = isScrobbleAvailable,
    )
}

/**
 * Loads [posts] again when this view model asks, and tells it when a load from the newest post starts.
 * A requested load also scrolls [listState] to the top; an automatic one happens only if it is there.
 */
@Composable
private fun TimelineViewModel.RefreshEffects(
    posts: LazyPagingItems<Post>,
    listState: LazyListState,
) {
    LaunchedEffect(this) {
        refreshRequests.collect {
            posts.refresh()
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(this) {
        autoRefreshes.collect { if (listState.firstVisibleItemIndex == 0) posts.refresh() }
    }
    LaunchedEffect(posts) {
        snapshotFlow { posts.loadState.refresh is LoadState.Loading }
            .distinctUntilChanged()
            .collect { isLoading -> if (isLoading) onRefreshStarted() }
    }
}

/**
 * The state to lay the list out with: [listState], or a stand-in while it holds a place further down
 * and [isAwaitingPosts]. After a restore the pages arrive a moment after the first frame, and a list
 * laid out without them would move the place back to the top.
 */
@Composable
private fun rememberLaidOutState(
    listState: LazyListState,
    isAwaitingPosts: Boolean,
): LazyListState {
    val isScrolled by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    return if (isAwaitingPosts && isScrolled) rememberLazyListState() else listState
}
