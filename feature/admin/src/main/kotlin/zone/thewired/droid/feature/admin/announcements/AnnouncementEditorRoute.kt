package zone.thewired.droid.feature.admin.announcements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.feature.admin.announcements.AnnouncementEditorViewModel.Factory

/**
 * The announcement editor for the server of the account whose `storageKey` is [account]: a new announcement when
 * [announcementId] is null, else that one. Closes through [onDone] once saved. Hilt builds the view model unless
 * [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun AnnouncementEditorRoute(
    account: String,
    announcementId: String?,
    handle: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: Factory -> factory.create(account = account, announcementId = announcementId) }
    val given = viewModelFactory?.let { viewModel<AnnouncementEditorViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fields =
        remember(viewModel) {
            AnnouncementEditorFields(text = viewModel.text, starts = viewModel.starts, ends = viewModel.ends)
        }
    val actions =
        remember(viewModel, onDone) {
            AnnouncementEditorActions(
                onBack = onDone,
                onRetry = viewModel::reload,
                onSetAllDay = viewModel::setAllDay,
                onSave = viewModel::save,
                onDismissError = viewModel::dismissError,
            )
        }
    val currentOnDone by rememberUpdatedState(onDone)
    SideEffect(key1 = state.isSaved) {
        if (state.isSaved) currentOnDone()
    }
    AnnouncementEditorScreen(
        account = handle,
        isEditing = viewModel.isEditing,
        state = state,
        fields = fields,
        actions = actions,
        modifier = modifier,
    )
}
