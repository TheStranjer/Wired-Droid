package zone.thewired.droid.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.post.PostNavigation
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The search of the account whose `storageKey` is [account], wired to its view model: it shows the
 * query and what was found, sends the reader where [navigation] says and names what went wrong. The view
 * model comes from Hilt, with [account] as its argument, unless [viewModelFactory] is given; tests pass a
 * factory of fakes.
 */
@Composable
public fun SearchRoute(
    account: String,
    navigation: PostNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: SearchViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<SearchViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    PostEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    Box(modifier = modifier.fillMaxSize()) {
        SearchScreen(
            query = viewModel.query,
            state = state,
            tab = tab,
            now = rememberNow(),
            actions =
                SearchActions(
                    onOpenAccount = navigation.onOpenProfile,
                    onOpenHashtag = navigation.onOpenHashtag,
                    onAction = viewModel::onPostAction,
                    onRetry = viewModel::onRetry,
                    onRefresh = viewModel::refresh,
                    onSearch = viewModel::searchNow,
                    onSelectTab = viewModel::selectTab,
                    onLoadMore = viewModel::loadMore,
                ),
            modifier = Modifier.fillMaxSize(),
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
