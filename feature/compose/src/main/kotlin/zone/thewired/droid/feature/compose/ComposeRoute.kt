package zone.thewired.droid.feature.compose

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.time.rememberNow
import java.time.ZoneId
import kotlin.time.Instant

/**
 * The composer of the account whose `storageKey` is [account], beginning as [start] says, wired to its view
 * model. [onFinish] runs once the post was sent, with the published post, as the server answered it, or null
 * when the post was only scheduled, and the words that confirm it, and [onClose] runs when the reader leaves
 * without sending. The view model comes from
 * Hilt, with [account] and [start] as its arguments, unless [viewModelFactory] is given; tests pass a factory
 * of fakes. Leaving with back or X keeps the draft; opening the composer again for the same post or a new post
 * restores it. When [onOpenDrafts] is given, the composer offers the list of kept drafts; the draft being
 * written is kept before it runs. An edit is never kept, so it offers no list, and a saved edit runs
 * [onClose]. [onWorkChange] is told, now and after each change, whether the draft holds something unsent and
 * whether it is being sent or a file of it uploaded; it keeps being told while the composer is hidden.
 */
@Composable
public fun ComposeRoute(
    account: String,
    start: ComposeStart,
    onFinish: (post: Post?, confirmation: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrafts: (() -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
    onWorkChange: (hasUnsentText: Boolean, isSending: Boolean) -> Unit = { _, _ -> },
) {
    val create = { factory: ComposeViewModel.Factory -> factory.create(account, start) }
    val given = viewModelFactory?.let { viewModel<ComposeViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnWorkChange by rememberUpdatedState(onWorkChange)
    SideEffect(key1 = viewModel) {
        viewModel.reportWork { hasUnsentText, isSending -> currentOnWorkChange(hasUnsentText, isSending) }
    }
    val snackbar = remember { SnackbarHostState() }
    ComposeEventEffect(events = viewModel.events, onFinish = onFinish, onClose = onClose, snackbar = snackbar)
    val pickMedia = rememberMediaPicker(slots = state.mediaSlots, onPick = viewModel::addMedia)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch {
            viewModel.saveDraft()
            onClose()
        }
    }
    BackHandler(onBack = close)
    val openDrafts: (() -> Unit)? =
        onOpenDrafts?.takeIf { start.editId == null }?.let { open ->
            {
                scope.launch {
                    viewModel.saveDraft()
                    open()
                }
            }
        }
    ComposeScreen(
        state = state,
        now = rememberNow(),
        actions = viewModel.toActions(onClose = close, onAddMedia = pickMedia, onOpenDrafts = openDrafts),
        snackbar = snackbar,
        modifier = modifier,
    )
}

/**
 * Carries out the view model's [events]: [onFinish] with the published post and its confirmation after a send,
 * or without a post after a schedule, [onClose] after an edit is saved or the draft is discarded, a message
 * on [snackbar] for a failure.
 */
@Composable
private fun ComposeEventEffect(
    events: Flow<ComposeEvent>,
    onFinish: (post: Post?, confirmation: String) -> Unit,
    onClose: () -> Unit,
    snackbar: SnackbarHostState,
) {
    val currentOnFinish by rememberUpdatedState(onFinish)
    val currentOnClose by rememberUpdatedState(onClose)
    val failureMessage = stringResource(R.string.compose_failed)
    val posted = stringResource(R.string.compose_posted)
    val resources = LocalResources.current
    LaunchedEffect(events) {
        events.collect { event ->
            when (event) {
                is ComposeEvent.Sent -> currentOnFinish(event.post, posted)
                is ComposeEvent.Edited -> currentOnClose()
                is ComposeEvent.Scheduled -> currentOnFinish(null, resources.scheduledFor(event.at))
                is ComposeEvent.ShowError -> launch { snackbar.showSnackbar(failureMessage) }
                is ComposeEvent.Discarded -> currentOnClose()
            }
        }
    }
}

/** The words that confirm a post scheduled for [at], in the device's time zone. */
private fun Resources.scheduledFor(at: Instant): String =
    getString(R.string.compose_scheduled_for, at.scheduleLabel(ZoneId.systemDefault()))
