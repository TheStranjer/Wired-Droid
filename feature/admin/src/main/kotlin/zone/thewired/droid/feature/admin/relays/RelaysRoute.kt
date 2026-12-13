package zone.thewired.droid.feature.admin.relays

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The relays of the server of the account whose `storageKey` is [account], wired to their view model, which Hilt
 * builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun RelaysRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: RelaysViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<RelaysViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack) {
            RelaysActions(
                onBack = onBack,
                onRetry = viewModel::reload,
                onFollow = viewModel::follow,
                onUnfollow = viewModel::unfollow,
                onDismissError = viewModel::dismissError,
            )
        }
    RelaysScreen(
        account = handle,
        state = state,
        address = viewModel.address,
        actions = actions,
        modifier = modifier,
    )
}
