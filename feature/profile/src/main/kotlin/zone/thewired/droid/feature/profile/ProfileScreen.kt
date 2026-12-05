package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.AccountPostsFilter
import zone.thewired.droid.core.ui.post.PostList
import kotlin.time.Instant

/**
 * A profile: the account's header above its posts, with failures shown through [snackbar]. [now] is
 * a parameter so the caller decides when ages tick. Pulled down, it fetches the profile and the
 * posts again. Under a loaded header, tabs pick which posts show, with [filter] marked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileScreen(
    header: ProfileHeaderState,
    posts: LazyPagingItems<Post>,
    now: Instant,
    actions: ProfileActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
    filter: AccountPostsFilter = AccountPostsFilter.Posts,
) {
    val isHeaderRefreshing = (header as? ProfileHeaderState.Loaded)?.isRefreshing == true
    val arePostsRefreshing = posts.loadState.refresh is LoadState.Loading && posts.itemCount > 0
    Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        PullToRefreshBox(
            isRefreshing = isHeaderRefreshing || arePostsRefreshing,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            PostList(
                posts = posts,
                now = now,
                onAction = actions.onAction,
                header = {
                    Column {
                        ProfileHeader(state = header, actions = actions)
                        if (header is ProfileHeaderState.Loaded) {
                            ProfileTabs(selected = filter, onSelect = actions.onSelectFilter)
                        }
                    }
                },
                filterContext = FilterContext.Account,
            )
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
