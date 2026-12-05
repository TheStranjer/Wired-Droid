package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.post.PostNavigation
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The notifications of the account whose `storageKey` is [account], wired to their view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and names what went wrong.
 * The view model comes from Hilt, with [account] as its argument, unless [viewModelFactory] is given;
 * tests pass a factory of fakes. [onOpenFollowRequests] opens the screen of waiting follow requests.
 */
@Composable
public fun NotificationsRoute(
    account: String,
    navigation: PostNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    onOpenFollowRequests: () -> Unit = {},
) {
    val create = { factory: NotificationsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<NotificationsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val items = viewModel.notifications.collectAsLazyPagingItems()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    PostEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    LaunchedEffect(viewModel) {
        viewModel.refreshRequests.collect {
            items.refresh()
            listState.scrollToItem(0)
        }
    }
    // A new kind starts at the top. The kind already chosen is skipped, so coming back keeps the reader's place.
    LaunchedEffect(viewModel) {
        viewModel.state
            .map { it.filter }
            .distinctUntilChanged()
            .drop(1)
            .collect { listState.scrollToItem(0) }
    }
    LaunchedEffect(viewModel) {
        viewModel.autoRefreshes.collect { if (listState.firstVisibleItemIndex == 0) items.refresh() }
    }
    LaunchedEffect(items) {
        snapshotFlow { items.loadState.refresh is LoadState.Loading }
            .distinctUntilChanged()
            .collect { isLoading -> if (isLoading) viewModel.onRefreshStarted() }
    }
    Box(modifier = modifier.fillMaxSize()) {
        NotificationsScreen(
            items = items,
            now = rememberNow(),
            onAction = viewModel::onPostAction,
            onOpenAccount = viewModel::onOpenAccount,
            state = state,
            onShowNew = viewModel::showNew,
            listState = listState,
            onSelectFilter = viewModel::selectFilter,
            onAnswerFollowRequest = viewModel::answerFollowRequest,
            onOpenFollowRequests = onOpenFollowRequests,
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
