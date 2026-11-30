package zone.thewired.droid.feature.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The search of the account whose `storageKey` is [account], wired to its view model: it shows the
 * query and what was found, and sends the reader where [navigation] says. The view model comes from
 * Hilt, with [account] as its argument, unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun SearchRoute(
    account: String,
    navigation: SearchNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: SearchViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<SearchViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SearchEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    Box(modifier = modifier.fillMaxSize()) {
        SearchScreen(
            query = query,
            state = state,
            now = rememberNow(),
            actions =
                SearchActions(
                    onQueryChange = viewModel::onQueryChange,
                    onOpenAccount = navigation.onOpenProfile,
                    onOpenHashtag = navigation.onOpenHashtag,
                    onAction = viewModel::onPostAction,
                    onRetry = viewModel::onRetry,
                ),
            modifier = Modifier.fillMaxSize(),
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** Carries out the view model's [events]: navigation through [navigation], web addresses and failures. */
@Composable
private fun SearchEventEffect(
    events: Flow<SearchEvent>,
    navigation: SearchNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.search_failed)
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(failureMessage) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: SearchEvent): Boolean {
    val url = (event as? SearchEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
