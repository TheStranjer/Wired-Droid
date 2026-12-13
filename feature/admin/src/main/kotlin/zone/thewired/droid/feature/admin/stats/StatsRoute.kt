package zone.thewired.droid.feature.admin.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The stats of the server of the account whose `storageKey` is [account], wired to their view model, which Hilt
 * builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun StatsRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: StatsViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<StatsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    StatsScreen(
        account = handle,
        state = state,
        onBack = onBack,
        onRefresh = viewModel::reload,
        modifier = modifier,
    )
}
