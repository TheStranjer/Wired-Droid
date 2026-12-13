package zone.thewired.droid.feature.admin.log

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
 * The moderation log of the server of the account whose `storageKey` is [account], wired to its view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun ModerationLogRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ModerationLogViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<ModerationLogViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val search by viewModel.search.collectAsStateWithLifecycle()
    val entries = viewModel.entries.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack) {
            ModerationLogActions(onBack = onBack, onSearch = viewModel::applySearch)
        }
    ModerationLogScreen(
        account = handle,
        search = search,
        searchField = viewModel.searchField,
        entries = entries,
        actions = actions,
        modifier = modifier,
    )
}
