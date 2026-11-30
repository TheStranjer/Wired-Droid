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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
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
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The notifications of the account whose `storageKey` is [account], wired to their view model: it
 * shows the pages, refreshes them, sends the reader where [navigation] says and tells about failures.
 * The view model comes from Hilt, with [account] as its argument, unless [viewModelFactory] is given;
 * tests pass a factory of fakes.
 */
@Composable
public fun NotificationsRoute(
    account: String,
    navigation: NotificationsNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: NotificationsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<NotificationsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val items = viewModel.notifications.collectAsLazyPagingItems()
    val newCount by viewModel.newCount.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    NotificationsEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    LaunchedEffect(viewModel) {
        viewModel.refreshRequests.collect {
            items.refresh()
            listState.scrollToItem(0)
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        NotificationsScreen(
            items = items,
            now = rememberNow(),
            onAction = viewModel::onPostAction,
            onOpenAccount = viewModel::onOpenAccount,
            newCount = newCount,
            onShowNew = viewModel::showNew,
            listState = listState,
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** Carries out the view model's [events]: navigation through [navigation], web addresses and failures. */
@Composable
private fun NotificationsEventEffect(
    events: Flow<NotificationsEvent>,
    navigation: NotificationsNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.notifications_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(failureMessage) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: NotificationsEvent): Boolean {
    val url = (event as? NotificationsEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
