package zone.thewired.droid.feature.settings.filters

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The editor of the filter [filterId] (null: a new one) of the account whose key is [account], wired to its view
 * model, which Hilt builds unless [viewModelFactory] is given (tests). [onDone] runs once the filter was saved, and
 * when the reader cancels.
 */
@Composable
public fun FilterEditorRoute(
    account: String,
    filterId: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: FilterEditorViewModel.Factory -> factory.create(account = account, filterId = filterId) }
    val given = viewModelFactory?.let { viewModel<FilterEditorViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                FilterEditorEvent.Saved -> currentOnDone()
            }
        }
    }
    val actions =
        remember(viewModel, onDone) {
            FilterEditorActions(
                onCancel = onDone,
                onAddKeyword = viewModel::addKeyword,
                onRemoveKeyword = viewModel::removeKeyword,
                onSetWholeWord = viewModel::setWholeWord,
                onSetContext = viewModel::setContext,
                onSetAction = viewModel::setAction,
                onSetExpiry = viewModel::setExpiry,
                onSave = viewModel::save,
            )
        }
    FilterEditorScreen(
        state = state,
        title = viewModel.title,
        keywords = viewModel.keywords,
        actions = actions,
        isNew = filterId == null,
        modifier = modifier,
    )
}
