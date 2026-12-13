package zone.thewired.droid.feature.admin.frontends

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The frontends of the server of the account whose `storageKey` is [account], wired to their view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun FrontendsRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: FrontendsViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<FrontendsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack) {
            FrontendsActions(
                onBack = onBack,
                onRetry = viewModel::reload,
                onInstall = viewModel::install,
                onMakeDefault = viewModel::makeDefault,
                onDismiss = viewModel::dismiss,
            )
        }
    FrontendsScreen(account = handle, state = state, actions = actions, modifier = modifier)
}
