package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.ui.post.PostList
import kotlin.time.Instant

/**
 * A profile: the account's header above its posts, with failures shown through [snackbar]. [now] is
 * a parameter so the caller decides when ages tick.
 */
@Composable
internal fun ProfileScreen(
    header: ProfileHeaderState,
    posts: LazyPagingItems<Post>,
    now: Instant,
    actions: ProfileActions,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        PostList(
            posts = posts,
            now = now,
            onAction = actions.onAction,
            header = { ProfileHeader(state = header, actions = actions) },
        )
        SnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomStart))
    }
}
