package zone.thewired.droid.feature.lists

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The members of the list [listId], titled [title], of the account whose key is [account], wired to its view model,
 * which Hilt builds unless [viewModelFactory] is given (tests). [onOpenProfile] opens a tapped account.
 */
@Composable
public fun ListMembersRoute(
    account: String,
    listId: String,
    title: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ListMembersViewModel.Factory -> factory.create(account = account, listId = listId) }
    val given = viewModelFactory?.let { viewModel<ListMembersViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val members = viewModel.members.collectAsLazyPagingItems()
    LaunchedEffect(viewModel) {
        viewModel.refreshRequests.collect { members.refresh() }
    }
    val actions =
        remember(viewModel, onBack, onOpenProfile) {
            ListMembersActions(
                onBack = onBack,
                onSearch = viewModel::search,
                onAdd = viewModel::add,
                onRemove = viewModel::remove,
                onOpenProfile = onOpenProfile,
                onDismissError = viewModel::dismissError,
            )
        }
    ListMembersScreen(
        title = title,
        state = state,
        query = viewModel.query,
        members = members,
        actions = actions,
        modifier = modifier,
    )
}
