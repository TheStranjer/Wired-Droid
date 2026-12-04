package zone.thewired.droid.feature.settings.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The filter list of the account whose key is [account], wired to its view model, which Hilt builds unless
 * [viewModelFactory] is given (tests). It loads again whenever the screen comes back, so a filter saved in the editor
 * shows at once. [handle] is what the header shows as the active account.
 */
@Composable
public fun FiltersRoute(
    account: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
    handle: String? = null,
) {
    val create = { factory: FiltersViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<FiltersViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Saved, not just remembered: the screen leaves the composition while the editor covers it.
    var isFirstResume by rememberSaveable { mutableStateOf(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // The view model loads as it is created, so the first resume has nothing to add.
        if (isFirstResume) {
            isFirstResume = false
        } else {
            viewModel.refresh()
        }
    }
    val actions =
        remember(viewModel, onBack, onAdd, onEdit) {
            FiltersActions(
                onBack = onBack,
                onAdd = onAdd,
                onEdit = onEdit,
                onDelete = viewModel::delete,
                onRetry = viewModel::refresh,
                onDismissError = viewModel::dismissError,
            )
        }
    FiltersScreen(state = state, actions = actions, now = rememberNow(), modifier = modifier, account = handle)
}
