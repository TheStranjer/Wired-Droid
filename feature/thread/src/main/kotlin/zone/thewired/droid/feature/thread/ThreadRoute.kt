package zone.thewired.droid.feature.thread

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.post.PostNavigation
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The thread around the post [postId] of the account whose `storageKey` is [account], wired to its
 * view model: it shows the posts, retries a failed load, refreshes on a pull, sends the reader where
 * [navigation] says and names what went wrong. [onBack] leaves the thread. The view model comes from
 * Hilt, with [account] and [postId] as its arguments, unless [viewModelFactory] is given; tests pass
 * a factory of fakes.
 */
@Composable
public fun ThreadRoute(
    account: String,
    postId: String,
    navigation: PostNavigation,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ThreadViewModel.Factory -> factory.create(account, postId) }
    val given = viewModelFactory?.let { viewModel<ThreadViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    PostEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    Box(modifier = modifier) {
        ThreadScreen(
            state = state,
            now = rememberNow(),
            actions =
                ThreadActions(
                    onAction = viewModel::onPostAction,
                    onRetry = viewModel::retry,
                    onRefresh = viewModel::refresh,
                    onBack = onBack,
                ),
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
