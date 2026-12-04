package zone.thewired.droid.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The [kind] list of the account [accountId], read as the account whose `storageKey` is [account], wired to
 * its view model; [onOpenProfile] opens a tapped account. The view model comes from Hilt unless
 * [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun FollowListRoute(
    account: String,
    accountId: String,
    kind: FollowListKind,
    onOpenProfile: (accountId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: FollowListViewModel.Factory -> factory.create(account, accountId, kind) }
    val given = viewModelFactory?.let { viewModel<FollowListViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    FollowListScreen(
        kind = kind,
        accounts = viewModel.accounts.collectAsLazyPagingItems(),
        onOpenAccount = onOpenProfile,
        modifier = modifier,
    )
}
