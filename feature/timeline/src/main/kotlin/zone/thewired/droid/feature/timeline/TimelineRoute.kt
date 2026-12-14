package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The timeline [kind] of the account whose `storageKey` is [account], wired to its view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and names what went wrong.
 * It refreshes on its own when the view model asks and the reader is at the top, and forgets the count
 * of new posts whenever the list refreshes. The timeline shown (home, local, federated or a list) is kept
 * in saved state and survives the process being killed; switching starts the new one at the top. The reader's
 * lists load again whenever the screen comes back. The home timeline opens at the post that was at the top of the
 * screen when the reader left it. The view model comes from Hilt, with [account] and the shown kind as its
 * arguments, unless [viewModelFactory] is given; tests pass a factory of fakes. [startsOnDefault] says whether to
 * open the account's default timeline the first time this screen is built.
 */
@Composable
public fun TimelineRoute(
    account: String,
    kind: TimelineKind,
    navigation: TimelineNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    startsOnDefault: Boolean = false,
) {
    var savedKind by rememberSaveable(stateSaver = timelineKindSaver) { mutableStateOf(kind) }
    val create = { factory: TimelineViewModel.Factory -> factory.create(account, savedKind) }
    val given = viewModelFactory?.let { viewModel<TimelineViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val posts = key(state.listGeneration) { viewModel.posts.collectAsLazyPagingItems() }
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    PostEventEffect(events = viewModel.events, navigation = navigation.post, snackbar = snackbar)
    viewModel.ListEffects(posts = posts, listState = listState, restoreKey = state.restoreKey, snackbar = snackbar)
    viewModel.ImpressionEffect(posts = posts, listState = listState)
    viewModel.ListsRefreshEffect()
    viewModel.DefaultTimelineEffect(startsOnDefault)
    LaunchedEffect(state.kind) {
        if (state.kind != savedKind) {
            listState.scrollToItem(0)
            savedKind = state.kind
        }
    }
    // A switch is not held back: scrolling to the top waits until the list has been laid out.
    val isAwaitingPosts = posts.itemCount == 0 && state.kind == savedKind
    TimelineScreen(
        state = state,
        posts = posts,
        now = rememberNow(),
        actions =
            TimelineActions(
                onSelectKind = viewModel::selectKind,
                onRefresh = { viewModel.reload(posts = posts, cause = "pulled down") },
                onAction = viewModel::onPostAction,
                onCompose = navigation.onCompose,
                onShowNew = viewModel::showNew,
                onScrobble = navigation.onScrobble,
                onOpenLists = navigation.onOpenLists,
                onToggleInterest = viewModel::toggleInterest,
                onFollowInterests = viewModel::followInterests,
                onSkipInterests = viewModel::skipInterests,
                onChooseConsent = viewModel::chooseConsent,
                onPostponeConsent = viewModel::postponeConsent,
            ),
        snackbar = snackbar,
        modifier = modifier,
        listState = rememberLaidOutState(listState = listState, isAwaitingPosts = isAwaitingPosts),
    )
}

/**
 * Loads [posts] again when this view model asks, and tells it when a load from the newest post starts.
 * A requested load also scrolls [listState] to the top; an automatic one happens only if it is there and no
 * load from the newest post is under way.
 * Brings the post [restoreKey] back to the top of the screen, saying through [snackbar] when it is too far back
 * to find, and tells the view model which post is there.
 */
@Composable
private fun TimelineViewModel.ListEffects(
    posts: LazyPagingItems<Post>,
    listState: LazyListState,
    restoreKey: String?,
    snackbar: SnackbarHostState,
) {
    // The screen's scope: restoring ends the search's own effect, which would take the message with it.
    val scope = rememberCoroutineScope()
    val tooFarBack = stringResource(R.string.timeline_place_too_far)
    ReadingPlaceEffect(
        restoreKey = restoreKey,
        posts = posts,
        listState = listState,
        onRestore = { isTooFarBack ->
            onRestored()
            if (isTooFarBack) scope.launch { snackbar.showSnackbar(tooFarBack) }
        },
        onTopPost = ::onTopPost,
    )
    LaunchedEffect(this, posts) {
        refreshRequests.collect {
            reload(posts = posts, cause = "the view model asked")
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(this, posts) {
        autoRefreshes.collect { if (listState.firstVisibleItemIndex == 0) reloadUnlessLoading(posts) }
    }
    LaunchedEffect(posts) {
        snapshotFlow { posts.loadState.refresh is LoadState.Loading }
            .distinctUntilChanged()
            .collect { isLoading -> if (isLoading) onRefreshStarted() }
    }
}

/** Loads [posts] from the newest post again, noting [cause] for failure reports. */
private fun TimelineViewModel.reload(
    posts: LazyPagingItems<Post>,
    cause: String,
) {
    debug("first page wanted: $cause")
    posts.refresh()
}

/**
 * Loads [posts] from the newest post again by itself, unless such a load is under way: that one brings what is
 * new, and starting over would ask the server for the first page twice.
 */
private fun TimelineViewModel.reloadUnlessLoading(posts: LazyPagingItems<Post>) {
    if (posts.loadState.refresh is LoadState.Loading) {
        debug("automatic reload skipped: the first page is loading")
    } else {
        reload(posts = posts, cause = "automatic reload")
    }
}

/**
 * Loads the reader's lists again on every resume after the first, so lists created or renamed elsewhere show in
 * the switcher when the reader comes back. The view model loads them as it is created.
 */
@Composable
private fun TimelineViewModel.ListsRefreshEffect() {
    // Saved, not just remembered: the timeline leaves the composition while another screen covers it.
    var isFirstResume by rememberSaveable { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (isFirstResume) {
            isFirstResume = false
        } else {
            refreshLists()
        }
    }
}

/** Opens the account's default timeline, once for the screen, where [startsOnDefault]. */
@Composable
private fun TimelineViewModel.DefaultTimelineEffect(startsOnDefault: Boolean) {
    // Saved, so a restored screen keeps the timeline the reader was on.
    var isDefaultPending by rememberSaveable { mutableStateOf(startsOnDefault) }
    SideEffect(key1 = this) {
        if (isDefaultPending) {
            isDefaultPending = false
            openDefault()
        }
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
