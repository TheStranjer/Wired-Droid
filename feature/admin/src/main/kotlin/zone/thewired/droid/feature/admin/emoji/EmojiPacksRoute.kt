package zone.thewired.droid.feature.admin.emoji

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
 * The emoji packs of the server of the account whose `storageKey` is [account], wired to their view model, which
 * Hilt builds unless [viewModelFactory] is given (tests). [handle] names the account in the header.
 */
@Composable
public fun EmojiPacksRoute(
    account: String,
    handle: String?,
    onBack: () -> Unit,
    onOpenPack: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRemote: (() -> Unit)? = null,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: EmojiPacksViewModel.Factory -> factory.create(account = account) }
    val given = viewModelFactory?.let { viewModel<EmojiPacksViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val packs = viewModel.packs.collectAsLazyPagingItems()
    val actions =
        remember(viewModel, onBack, onOpenPack, onOpenRemote) {
            EmojiPacksActions(
                onBack = onBack,
                onOpenPack = onOpenPack,
                onCreatePack = viewModel::createPack,
                onReload = viewModel::reload,
                onDismissNotice = viewModel::dismissNotice,
                onDismissError = viewModel::dismissError,
                onOpenRemote = onOpenRemote,
            )
        }
    // Coming back from a pack that was changed or deleted shows the list as it now is.
    LifecycleResumeEffect(packs) {
        packs.refresh()
        onPauseOrDispose { }
    }
    EmojiPacksScreen(
        account = handle,
        state = state,
        newPackName = viewModel.newPackName,
        packs = packs,
        actions = actions,
        modifier = modifier,
    )
}
