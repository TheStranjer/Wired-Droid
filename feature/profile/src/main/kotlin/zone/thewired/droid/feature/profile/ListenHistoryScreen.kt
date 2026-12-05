package zone.thewired.droid.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.ui.post.pagedListFooter
import kotlin.time.Instant

/**
 * Every listen of one account, newest first, page by page, under a `> listens` header with a back button
 * ([onBack]). Each row shows the title, the artist and album when known, the length and the age against
 * [now], and the app it was played in while [isSourceShown]; a row with a link opens it through [onOpenLink].
 * The list's footer tells about loading, emptiness and failures.
 */
@Composable
public fun ListenHistoryScreen(
    listens: LazyPagingItems<Scrobble>,
    now: Instant,
    onOpenLink: (String) -> Unit,
    onBack: () -> Unit,
    isSourceShown: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        ScreenHeader(title = stringResource(R.string.listen_history_title), onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(count = listens.itemCount, key = listens.itemKey { it.id }) { index ->
                listens[index]?.let {
                    ListenHistoryRow(listen = it, now = now, onOpenLink = onOpenLink, isSourceShown = isSourceShown)
                }
            }
            pagedListFooter(listens)
        }
    }
}
