package zone.thewired.droid.feature.notifications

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
import androidx.paging.compose.collectAsLazyPagingItems
import zone.thewired.droid.core.ui.post.PostEventEffect
import zone.thewired.droid.core.ui.post.PostNavigation

/**
 * The follow requests waiting for the account whose `storageKey` is [account], wired to their view model: a tap on
 * an account opens its profile through [navigation], and failures show in a snackbar. The view model comes from
 * Hilt unless [viewModelFactory] is given; tests pass a factory of fakes.
 */
@Composable
public fun FollowRequestsRoute(
    account: String,
    navigation: PostNavigation,
    modifier: Modifier = Modifier,
    viewModelFactory: ViewModelProvider.Factory? = null,
) {
    val create = { factory: FollowRequestsViewModel.Factory -> factory.create(account) }
    val given = viewModelFactory?.let { viewModel<FollowRequestsViewModel>(factory = it) }
    val viewModel = given ?: hiltViewModel(creationCallback = create)
    val items = viewModel.requests.collectAsLazyPagingItems()
    val answers by viewModel.answers.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    PostEventEffect(events = viewModel.events, navigation = navigation, snackbar = snackbar)
    Box(modifier = modifier.fillMaxSize()) {
        FollowRequestsScreen(
            items = items,
            answers = FollowAnswers(answers),
            onAnswer = viewModel::answer,
            onOpenAccount = viewModel::onOpenAccount,
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
