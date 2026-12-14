package zone.thewired.droid.feature.settings.connected

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The Connected weights of the account whose key is [account], wired to its view model, which Hilt builds unless
 * [viewModelFactory] is given (tests). [handle] is what the header shows as the active account.
 */
@Composable
public fun ConnectedWeightsRoute(
    account: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    handle: String? = null,
) {
    val create = { factory: ConnectedWeightsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<ConnectedWeightsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack) {
            ConnectedWeightsActions(
                onBack = onBack,
                onPreview = viewModel::preview,
                onSave = viewModel::save,
                onReset = viewModel::reset,
                onRetry = viewModel::load,
                onDismissError = viewModel::dismissError,
                onSetConsent = viewModel::setConsent,
                onSetLanguageFilter = viewModel::setLanguageFilter,
                onSetModelShared = viewModel::setModelShared,
                onSetLanguages = viewModel::setLanguages,
            )
        }
    ConnectedWeightsScreen(state = state, actions = actions, modifier = modifier, account = handle)
}
