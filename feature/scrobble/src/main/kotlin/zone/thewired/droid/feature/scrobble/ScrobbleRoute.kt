package zone.thewired.droid.feature.scrobble

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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

/**
 * The scrobble form of the account whose `storageKey` is [account], looking up [link] at once unless it is
 * null, wired to its view model. [onFinish] runs once the listen is posted and [onClose] when the reader
 * leaves without posting. [accountHandle] is the active account's handle, shown in the header. The view model
 * comes from Hilt, with [account] and [link] as its arguments, unless [viewModelFactory] is given; tests pass a
 * factory of fakes. [onSendingChange] is told, now and after each change, whether the listen is being sent; it
 * keeps being told while the form is hidden.
 */
@Composable
public fun ScrobbleRoute(
    account: String,
    link: String?,
    onFinish: () -> Unit,
    onClose: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    onSendingChange: (isSending: Boolean) -> Unit = {},
) {
    val create = { factory: ScrobbleViewModel.Factory -> factory.create(account, link) }
    val given = viewModelFactory?.let { viewModel<ScrobbleViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnSendingChange by rememberUpdatedState(onSendingChange)
    SideEffect(key1 = viewModel) { viewModel.reportSending { currentOnSendingChange(it) } }
    val snackbar = remember { SnackbarHostState() }
    ScrobbleEventEffect(events = viewModel.events, onFinish = onFinish, snackbar = snackbar)
    ScrobbleScreen(
        state = state,
        actions = viewModel.toActions(onClose = onClose),
        snackbar = snackbar,
        accountHandle = accountHandle,
        modifier = modifier,
    )
}

/** Carries out the view model's [events]: [onFinish] after a post, a message on [snackbar] for a failure. */
@Composable
private fun ScrobbleEventEffect(
    events: Flow<ScrobbleEvent>,
    onFinish: () -> Unit,
    snackbar: SnackbarHostState,
) {
    val currentOnFinish by rememberUpdatedState(onFinish)
    val failureMessage = stringResource(R.string.scrobble_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is ScrobbleEvent.Sent -> currentOnFinish()
                is ScrobbleEvent.ShowError -> launch { snackbar.showSnackbar(failureMessage) }
            }
        }
    }
}
