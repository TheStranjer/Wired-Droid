package zone.thewired.droid.feature.admin.emoji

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
import androidx.paging.compose.collectAsLazyPagingItems

/**
 * The emoji pack [packName] of the server of the account whose `storageKey` is [account], wired to its view model,
 * which Hilt builds unless [viewModelFactory] is given (tests). Leaves through [onBack] once the pack is deleted.
 * [handle] names the account in the header.
 */
@Composable
public fun EmojiPackRoute(
    account: String,
    packName: String,
    handle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: EmojiPackViewModel.Factory -> factory.create(account = account, packName = packName) }
    val given = viewModelFactory?.let { viewModel<EmojiPackViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val emoji = viewModel.emoji.collectAsLazyPagingItems()
    val fields =
        remember(viewModel, onBack) {
            EmojiPackFields(
                description = viewModel.description,
                license = viewModel.license,
                homepage = viewModel.homepage,
                fallbackSource = viewModel.fallbackSource,
                newShortcode = viewModel.newShortcode,
            )
        }
    val actions =
        remember(viewModel, onBack) {
            EmojiPackActions(
                onBack = onBack,
                onRetry = viewModel::reload,
                onSetShared = viewModel::setShared,
                onSave = viewModel::saveMetadata,
                onAddEmoji = viewModel::addEmoji,
                onRename = viewModel::renameEmoji,
                onDeleteEmoji = viewModel::deleteEmoji,
                onDeletePack = viewModel::deletePack,
                onDismissError = viewModel::dismissError,
            )
        }
    val currentOnBack by rememberUpdatedState(onBack)
    SideEffect(key1 = state.isDeleted) {
        if (state.isDeleted) currentOnBack()
    }
    EmojiPackScreen(
        packName = packName,
        state = state,
        fields = fields,
        emoji = emoji,
        actions = actions,
        modifier = modifier,
        account = handle,
    )
}
