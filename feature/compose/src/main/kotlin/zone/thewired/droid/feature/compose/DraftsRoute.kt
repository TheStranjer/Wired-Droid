package zone.thewired.droid.feature.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The kept drafts of the account whose `storageKey` is [account], wired to its view model. [onResume] opens
 * the composer on a draft's target; [onBack] leaves. The view model comes from Hilt unless
 * [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun DraftsRoute(
    account: String,
    onResume: (DraftTarget) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: DraftsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<DraftsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    DraftsScreen(
        state = state,
        now = rememberNow(),
        actions =
            DraftsActions(
                onResume = { onResume(it.toDraftTarget()) },
                onAskDelete = viewModel::askDelete,
                onConfirmDelete = viewModel::confirmDelete,
                onCancelDelete = viewModel::cancelDelete,
                onBack = onBack,
            ),
        modifier = modifier,
    )
}
