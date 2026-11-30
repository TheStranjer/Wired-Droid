package zone.thewired.droid.feature.thread

import androidx.compose.foundation.layout.Box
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The thread around the post [postId] of the account whose `storageKey` is [account], wired to its
 * view model: it shows the posts, retries a failed load, sends the reader where [navigation] says and
 * tells about failures. The view model comes from Hilt, with [account] and [postId] as its arguments,
 * unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun ThreadRoute(
    account: String,
    postId: String,
    navigation: ThreadNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ThreadViewModel.Factory -> factory.create(account, postId) }
    val given = viewModelFactory?.let { viewModel<ThreadViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ThreadEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    Box(modifier = modifier) {
        ThreadScreen(
            state = state,
            now = rememberNow(),
            onAction = viewModel::onPostAction,
            onRetry = viewModel::retry,
            onReply = { replyToId -> navigation.onReply(replyToId) },
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** Carries out the view model's [events]: navigation through [navigation], web addresses and failures. */
@Composable
private fun ThreadEventEffect(
    events: Flow<ThreadEvent>,
    navigation: ThreadNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.thread_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(failureMessage) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: ThreadEvent): Boolean {
    val url = (event as? ThreadEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
