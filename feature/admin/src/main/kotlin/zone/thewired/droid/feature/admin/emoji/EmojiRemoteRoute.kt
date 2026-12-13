package zone.thewired.droid.feature.admin.emoji

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The get-packs screen for the server of the account whose `storageKey` is [account], wired to its view model,
 * which Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun EmojiRemoteRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: EmojiRemoteViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<EmojiRemoteViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val packs = viewModel.packs.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack) {
            EmojiRemoteActions(
                onBack = onBack,
                onBrowse = viewModel::browse,
                onDownload = viewModel::download,
                onImport = viewModel::importFromDisk,
                onUploadArchive = viewModel::uploadArchive,
                onDismiss = viewModel::dismiss,
            )
        }
    EmojiRemoteScreen(
        state = state,
        serverField = viewModel.serverField,
        archiveName = viewModel.archiveName,
        packs = packs,
        actions = actions,
        modifier = modifier,
        account = handle,
    )
}
