package zone.thewired.droid.feature.compose

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The composer of the account whose `storageKey` is [account], for a reply to the post [replyToId] or,
 * with null, for a new post, wired to its view model. [onFinish] runs once the post is published and
 * [onClose] when the reader leaves without sending. The view model comes from Hilt, with [account] and
 * [replyToId] as its arguments, unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun ComposeRoute(
    account: String,
    replyToId: String?,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ComposeViewModel.Factory -> factory.create(account, replyToId) }
    val given = viewModelFactory?.let { viewModel<ComposeViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ComposeEventEffect(events = viewModel.events, onFinish = onFinish, snackbar = snackbar)
    ComposeScreen(
        state = state,
        now = rememberNow(),
        actions =
            ComposeActions(
                onTextChange = viewModel::onTextChange,
                onSpoilerChange = viewModel::onSpoilerChange,
                onToggleSpoiler = viewModel::toggleSpoiler,
                onSelectVisibility = viewModel::selectVisibility,
                onSend = viewModel::send,
                onClose = onClose,
            ),
        snackbar = snackbar,
        modifier = modifier,
    )
}

/** Carries out the view model's [events]: [onFinish] after a send, a message on [snackbar] for a failure. */
@Composable
private fun ComposeEventEffect(
    events: Flow<ComposeEvent>,
    onFinish: () -> Unit,
    snackbar: SnackbarHostState,
) {
    val currentOnFinish by rememberUpdatedState(onFinish)
    val failureMessage = stringResource(R.string.compose_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is ComposeEvent.Sent -> currentOnFinish()
                is ComposeEvent.ShowError -> launch { snackbar.showSnackbar(failureMessage) }
            }
        }
    }
}
