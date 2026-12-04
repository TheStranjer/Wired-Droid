package zone.thewired.droid.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The edit profile screen for [account] (its storage key); calls [onDone] once saved or cancelled.
 * [accountHandle] is the active account's handle, shown in the header.
 */
@Composable
public fun EditProfileRoute(
    account: String,
    onDone: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: EditProfileViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<EditProfileViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditProfileEvent.Saved -> currentOnDone()
            }
        }
    }
    val pickAvatar = rememberImagePicker(onPick = viewModel::onAvatarResult)
    val pickHeader = rememberImagePicker(onPick = viewModel::onHeaderResult)
    EditProfileScreen(
        state = state,
        fields = EditProfileFields(displayName = viewModel.displayName, note = viewModel.note, rows = viewModel.fields),
        actions =
            EditProfileActions(
                onAddField = viewModel::addField,
                onRemoveField = viewModel::removeField,
                onChangeAvatar = pickAvatar,
                onChangeHeader = pickHeader,
                onSave = viewModel::save,
                onCancel = onDone,
            ),
        accountHandle = accountHandle,
        modifier = modifier,
    )
}
