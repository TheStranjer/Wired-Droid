package zone.thewired.droid.feature.admin.connected

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The Connected status of the server of the account whose `storageKey` is [account], wired to its view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 * [onChangeSettings] opens where the settings are changed; without it, the screen offers no way there.
 */
@Composable
public fun ConnectedStatusRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    onChangeSettings: (() -> Unit)? = null,
) {
    val create = { factory: ConnectedStatusViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<ConnectedStatusViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConnectedStatusScreen(
        account = handle,
        state = state,
        onBack = onBack,
        onRefresh = viewModel::reload,
        modifier = modifier,
        onChangeSettings = onChangeSettings,
    )
}
