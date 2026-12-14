package zone.thewired.droid.feature.admin.config

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The instance config screen of the account whose `storageKey` is [account], wired to its view model, which Hilt
 * builds unless [viewModelFactory] is given (tests). [handle] is shown in the header. With [isOpenedOnConnected] the
 * screen starts on its connected tab, when it has one.
 */
@Composable
public fun ConfigRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    isOpenedOnConnected: Boolean = false,
) {
    val create = { factory: ConfigViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<ConfigViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack) {
            ConfigActions(
                onBack = onBack,
                onEdit = viewModel::edit,
                onReset = viewModel::reset,
                onApply = viewModel::apply,
                onDiscard = viewModel::discard,
                onRestart = viewModel::restart,
                onRetry = viewModel::reload,
                onDismissError = viewModel::dismissError,
            )
        }
    ConfigScreen(
        state = state,
        handle = handle,
        actions = actions,
        modifier = modifier,
        isOpenedOnConnected = isOpenedOnConnected,
    )
}
