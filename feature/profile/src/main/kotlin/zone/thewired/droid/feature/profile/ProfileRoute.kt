package zone.thewired.droid.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The profile of the account [accountId], seen as the account whose `storageKey` is [account], wired
 * to its view model: it shows the profile and the account's posts, follows and unfollows, sends the
 * reader where [navigation] says and tells about failures. The view model comes from Hilt, with
 * [account] and [accountId] as its arguments, unless [viewModelFactory] is given; tests pass a factory
 * of fakes.
 */
@Composable
public fun ProfileRoute(
    account: String,
    accountId: String,
    navigation: ProfileNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: ProfileViewModel.Factory -> factory.create(account, accountId) }
    val given = viewModelFactory?.let { viewModel<ProfileViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val header by viewModel.header.collectAsStateWithLifecycle()
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }
    DisposableEffect(viewModel) {
        viewModel.onShown()
        onDispose { }
    }
    ProfileEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    ProfileScreen(
        header = header,
        posts = posts,
        now = rememberNow(),
        actions =
            ProfileActions(
                onToggleFollow = viewModel::toggleFollow,
                onEditProfile = viewModel::onEditProfile,
                onAction = viewModel::onPostAction,
                onRetry = viewModel::reload,
                onLinkClick = viewModel::onLinkClick,
            ),
        snackbar = snackbar,
        modifier = modifier,
    )
}

/** Carries out the view model's [events]: navigation through [navigation], web addresses and failures. */
@Composable
private fun ProfileEventEffect(
    events: Flow<ProfileEvent>,
    navigation: ProfileNavigation,
    snackbar: SnackbarHostState,
) {
    val currentNavigation by rememberUpdatedState(navigation)
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.profile_error)
    LaunchedEffect(events) {
        events.collect { event ->
            val isDone = currentNavigation.handle(event) || uriHandler.tryOpen(event)
            if (!isDone) launch { snackbar.showSnackbar(failureMessage) }
        }
    }
}

/** Opens the address of [event], when it is one, and says whether anything could open it. */
private fun UriHandler.tryOpen(event: ProfileEvent): Boolean {
    val url = (event as? ProfileEvent.OpenUrl)?.url ?: return false
    return try {
        openUri(url)
        true
    } catch (ignored: IllegalArgumentException) {
        false
    }
}
