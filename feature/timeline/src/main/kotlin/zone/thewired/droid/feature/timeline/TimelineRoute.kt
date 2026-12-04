package zone.thewired.droid.feature.timeline

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The timeline [kind] of the account whose `storageKey` is [account], wired to its view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and tells about failures.
 * The view model comes from Hilt, with [account] and [kind] as its arguments, unless [viewModelFactory]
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
    TimelineEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    LaunchedEffect(viewModel) {
        viewModel.refreshRequests.collect {
            posts.refresh()
            listState.scrollToItem(0)
        }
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
                onCompose = { navigation.onCompose(null) },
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

/** Carries out the view model's [events]: navigation through [navigation], web addresses and failures. */
@Composable
private fun TimelineEventEffect(
    events: Flow<TimelineEvent>,
    navigation: TimelineNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.timeline_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(failureMessage) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: TimelineEvent): Boolean {
    val url = (event as? TimelineEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
