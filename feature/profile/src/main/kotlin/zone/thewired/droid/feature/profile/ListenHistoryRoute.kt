package zone.thewired.droid.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The listens of the account [accountId], read as the account whose `storageKey` is [account], wired to their
 * view model: links open in the browser and [onBack] leaves. Rows name each listen's app while the settings say
 * so. The view model comes from Hilt with [account] and [accountId] unless [viewModelFactory] is given; tests
 * pass a factory of fakes.
 */
@Composable
public fun ListenHistoryRoute(
    account: String,
    accountId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ListenHistoryViewModel.Factory -> factory.create(account, accountId) }
    val given = viewModelFactory?.let { viewModel<ListenHistoryViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val listens = viewModel.listens.collectAsLazyPagingItems()
    val isSourceShown by viewModel.sourceShown.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    ListenHistoryScreen(
        listens = listens,
        now = rememberNow(),
        onOpenLink = { url -> uriHandler.openSafely(url) },
        onBack = onBack,
        isSourceShown = isSourceShown,
        modifier = modifier,
    )
}

/** Opens [url]; a malformed link opens nothing. */
private fun UriHandler.openSafely(url: String) {
    try {
        openUri(url)
    } catch (ignored: IllegalArgumentException) {
        // Nothing can open the address, so the tap does nothing.
    }
}
