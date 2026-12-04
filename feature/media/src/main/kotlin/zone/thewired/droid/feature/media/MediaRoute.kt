package zone.thewired.droid.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The media of the post [postId], read as the account whose `storageKey` is [account], wired to its
 * view model: the viewer opens at the attachment at [index] and [onClose] leaves it. [accountHandle] is the
 * active account's handle, shown in the header. The view model comes from Hilt, with the first three as its
 * arguments, unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun MediaRoute(
    account: String,
    postId: String,
    index: Int,
    onClose: () -> Unit,
    accountHandle: String?,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: MediaViewModel.Factory -> factory.create(account, postId, index) }
    val given = viewModelFactory?.let { viewModel<MediaViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    MediaScreen(
        state = state,
        onClose = onClose,
        onRetry = viewModel::retry,
        accountHandle = accountHandle,
        modifier = modifier,
    )
}
