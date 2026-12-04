package zone.thewired.droid.feature.thread

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.model.EngagementKind

/**
 * The accounts behind the [kind] engagements of the post [postId], read as the account whose
 * `storageKey` is [account], wired to its view model: it shows them, retries a failed load, loads more,
 * refreshes on a pull and hands a tapped account's id to [onOpenProfile]. [onBack] leaves the list.
 * The view model comes from Hilt, with [account], [postId] and [kind] as its arguments, unless
 * [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun EngagementRoute(
    account: String,
    postId: String,
    kind: EngagementKind,
    onOpenProfile: (accountId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: EngagementViewModel.Factory -> factory.create(account, postId, kind) }
    val given = viewModelFactory?.let { viewModel<EngagementViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    EngagementScreen(
        state = state,
        kind = kind,
        actions =
            EngagementActions(
                onOpenProfile = onOpenProfile,
                onRetry = viewModel::retry,
                onLoadMore = viewModel::loadMore,
                onRefresh = viewModel::refresh,
                onBack = onBack,
            ),
        modifier = modifier,
    )
}
