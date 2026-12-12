package zone.thewired.droid.feature.admin.reports

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The report [reportId] of the server of the account whose `storageKey` is [account], wired to its view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header; [onOpenUser]
 * opens an account's admin page by id, or is null while the app has none.
 */
@Composable
public fun ReportRoute(
    account: String,
    reportId: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenUser: ((String) -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ReportViewModel.Factory -> factory.create(account = account, reportId = reportId) }
    val given = viewModelFactory?.let { viewModel<ReportViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        remember(viewModel, onBack, onOpenUser) {
            ReportActions(
                onBack = onBack,
                onRetry = viewModel::reload,
                onSetState = viewModel::setState,
                onAssignToSelf = viewModel::assignToSelf,
                onUnassign = viewModel::unassign,
                onAddNote = viewModel::addNote,
                onDeleteNote = viewModel::deleteNote,
                onDismissError = viewModel::dismissError,
                onOpenUser = onOpenUser,
            )
        }
    ReportScreen(
        state = state,
        noteDraft = viewModel.noteDraft,
        account = handle,
        now = rememberNow(),
        actions = actions,
        modifier = modifier,
    )
}
