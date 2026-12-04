package zone.thewired.droid.feature.dms

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
 * The chat [chatId] of the account whose `storageKey` is [account], wired to its view model: it shows
 * the messages, sends the draft, opens addresses outside the app and tells about failures. Hashtags and
 * profiles open through [navigation]. The view model comes from Hilt, with [account] and [chatId] as its
 * arguments, unless [viewModelFactory] is given; tests pass a factory of fakes. It loads the messages
 * again in place when the view model asks.
 * [onBack] leaves the chat; [accountHandle] is the active account's handle, shown in the header.
 */
@Composable
public fun ChatRoute(
    account: String,
    chatId: String,
    navigation: ChatNavigation,
    onBack: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ChatViewModel.Factory -> factory.create(account, chatId) }
    val given = viewModelFactory?.let { viewModel<ChatViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val isSending by viewModel.sending.collectAsStateWithLifecycle()
    val participant by viewModel.participant.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    ChatEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    val messages = viewModel.messages.collectAsLazyPagingItems()
    LaunchedEffect(viewModel) { viewModel.refreshRequests.collect { messages.refresh() } }
    ChatScreen(
        messages = messages,
        state =
            ChatUiState(
                ownId = viewModel.ownId.orEmpty(),
                handle = participant?.run { handle.toString() },
                isSending = isSending,
                accountHandle = accountHandle,
            ),
        now = rememberNow(),
        actions =
            ChatActions(
                draft = viewModel.draft,
                onSend = viewModel::send,
                onLinkClick = viewModel::onLinkClick,
                onOpenAttachment = viewModel::onOpenAttachment,
                onOpenParticipant = viewModel::onOpenParticipant,
                onRefresh = messages::refresh,
                onBack = onBack,
            ),
        snackbar = snackbar,
        modifier = modifier,
    )
}

/**
 * Carries out the view model's [events]: hashtags and profiles open through [navigation], web addresses
 * open outside the app, failures show in [snackbar].
 */
@Composable
private fun ChatEventEffect(
    events: Flow<ChatEvent>,
    navigation: ChatNavigation,
    snackbar: SnackbarHostState,
) {
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.dms_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            if (!navigation.handle(event) && !uriHandler.tryOpen(event)) {
                launch { snackbar.showSnackbar(failureMessage) }
            }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: ChatEvent): Boolean {
    val url = (event as? ChatEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
