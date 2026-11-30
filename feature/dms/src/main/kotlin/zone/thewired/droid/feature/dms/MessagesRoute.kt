package zone.thewired.droid.feature.dms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The private messages of the account whose `storageKey` is [account], wired to their view model: the
 * conversations and chats, and a tap on either goes where [navigation] says. The view model comes from
 * Hilt, with [account] as its argument, unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun MessagesRoute(
    account: String,
    navigation: MessagesNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: MessagesViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<MessagesViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val hasChats by viewModel.hasChats.collectAsStateWithLifecycle()
    val section by viewModel.section.collectAsStateWithLifecycle()
    MessagesScreen(
        state = MessagesUiState(hasChats = hasChats, section = section),
        conversations = viewModel.conversations.collectAsLazyPagingItems(),
        chats = viewModel.chats.collectAsLazyPagingItems(),
        now = rememberNow(),
        actions =
            MessagesActions(
                onSelectSection = viewModel::selectSection,
                onOpenThread = navigation.onOpenThread,
                onOpenChat = navigation.onOpenChat,
            ),
        modifier = modifier,
    )
}
