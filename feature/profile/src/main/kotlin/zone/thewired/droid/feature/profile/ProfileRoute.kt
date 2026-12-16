package zone.thewired.droid.feature.profile

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.time.rememberNow

/**
 * The profile of the account [accountId], seen as the account whose `storageKey` is [account], wired
 * to its view model: it shows the profile and the account's posts, follows, mutes and blocks, sends the
 * reader where [navigation] says and names what went wrong. The view model comes from Hilt, with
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
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val posts = viewModel.posts.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }
    val activity = LocalActivity.current
    DisposableEffect(viewModel) {
        viewModel.onShown()
        onDispose { viewModel.onHidden(isChangingConfigurations = activity?.isChangingConfigurations == true) }
    }
    PostEventEffect(events = viewModel.events, navigation = navigation.post, snackbar = snackbar)
    ProfileScreen(
        header = header,
        posts = posts,
        now = rememberNow(),
        actions =
            ProfileActions(
                onToggleFollow = viewModel::toggleFollow,
                onToggleMute = viewModel::toggleMute,
                onToggleBlock = viewModel::toggleBlock,
                onEditProfile = navigation.onEditProfile,
                onMessage = navigation.onMessage,
                onMention = navigation.onMention,
                onOpenListens = { navigation.onOpenListens(accountId) },
                onOpenFollowList = { kind -> navigation.onOpenFollowList(accountId, kind) },
                onAction = viewModel::onPostAction,
                onRetry = viewModel::reload,
                onRefresh = {
                    viewModel.refresh()
                    posts.refresh()
                },
                onSelectFilter = viewModel::selectFilter,
                onLinkClick = viewModel::onLinkClick,
                onOpenImage = navigation.onOpenImage,
                onModerate = navigation.onModerate?.let { open -> { open(accountId) } },
            ),
        snackbar = snackbar,
        modifier = modifier,
        filter = filter,
    )
}
