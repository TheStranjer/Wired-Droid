package zone.thewired.droid.feature.admin.users

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The accounts of the server of the account whose `storageKey` is [account], wired to its view model, which Hilt
 * builds unless [viewModelFactory] is given (tests). [handle] names the account in the header, and [onOpenUser]
 * opens the account with the given id.
 */
@Composable
public fun UsersRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: UsersViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<UsersViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val query by viewModel.query.collectAsStateWithLifecycle()
    val users = viewModel.users.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack, onOpenUser) {
            UsersActions(
                onBack = onBack,
                onSearch = viewModel::search,
                onSelectOrigin = viewModel::selectOrigin,
                onSelectStatus = viewModel::selectStatus,
                onSelectRole = viewModel::selectRole,
                onOpen = onOpenUser,
            )
        }
    UsersScreen(
        account = handle,
        query = query,
        searchText = viewModel.searchText,
        users = users,
        actions = actions,
        modifier = modifier,
    )
}
