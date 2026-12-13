package zone.thewired.droid.feature.admin.announcements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The announcements of the server of the account whose `storageKey` is [account], wired to their view model,
 * which Hilt builds unless [viewModelFactory] is given (tests). [onEdit] opens the editor (null: a new one).
 */
@Composable
public fun AnnouncementsRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    onEdit: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: AnnouncementsViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<AnnouncementsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val announcements = viewModel.announcements.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack, onEdit) {
            AnnouncementsActions(
                onBack = onBack,
                onEdit = onEdit,
                onDelete = viewModel::delete,
                onDismissError = viewModel::dismissError,
            )
        }
    // Coming back from the editor shows the list as it now is.
    LifecycleResumeEffect(announcements) {
        announcements.refresh()
        onPauseOrDispose { }
    }
    AnnouncementsScreen(
        account = handle,
        state = state,
        announcements = announcements,
        actions = actions,
        modifier = modifier,
    )
}
