package zone.thewired.droid.feature.lists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.protocol.session.TimelineList

/**
 * The lists of the account whose key is [account], wired to its view model, which Hilt builds unless
 * [viewModelFactory] is given (tests). [onOpen] opens a list's members. [handle] is what the header shows as the
 * active account.
 */
@Composable
public fun ListsRoute(
    account: String,
    onBack: () -> Unit,
    onOpen: (TimelineList) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    handle: String? = null,
) {
    val create = { factory: ListsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<ListsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack, onOpen) {
            ListsActions(
                onBack = onBack,
                onOpen = onOpen,
                onCreate = viewModel::create,
                onRename = { id, title -> viewModel.rename(listId = id, title = title) },
                onDelete = viewModel::delete,
                onRetry = viewModel::refresh,
                onDismissError = viewModel::dismissError,
            )
        }
    ListsScreen(
        state = state,
        newTitle = viewModel.newTitle,
        actions = actions,
        modifier = modifier,
        account = handle,
    )
}
