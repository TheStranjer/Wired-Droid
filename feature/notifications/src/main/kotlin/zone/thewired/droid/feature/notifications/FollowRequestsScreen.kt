package zone.thewired.droid.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText

/** The space around the parts of a row and beside the heading. */
private val ROW_PADDING = 12.dp

/** The width of the divider under a row. */
private val DIVIDER_THICKNESS = 1.dp

/**
 * The accounts that wait to follow, under a heading, pulled down to refresh. Each has its answer, which
 * [answers] holds once given and [onAnswer] gets when tapped; a tap elsewhere on it calls [onOpenAccount]. At
 * the end of the list it shows what is going on, or that there is nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FollowRequestsScreen(
    items: LazyPagingItems<Author>,
    answers: FollowAnswers,
    onAnswer: (Author, FollowAnswer) -> Unit,
    onOpenAccount: (Author) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background)) {
        PromptHeader(
            title = stringResource(R.string.follow_requests_title),
            modifier = Modifier.padding(horizontal = ROW_PADDING),
        )
        PullToRefreshBox(
            isRefreshing = items.loadState.refresh is LoadState.Loading,
            onRefresh = { items.refresh() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
                    items[index]?.let { author ->
                        FollowRequestRow(
                            author = author,
                            answer = answers.byAccount[author.id],
                            onAnswer = { onAnswer(author, it) },
                            onOpen = { onOpenAccount(author) },
                        )
                    }
                }
                pagedListFooter(items)
            }
        }
    }
}

/** The avatar, names and answer of [author], who waits to follow; tapping them calls [onOpen]. */
@Composable
private fun FollowRequestRow(
    author: Author,
    answer: FollowAnswer?,
    onAnswer: (FollowAnswer) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                url = author.avatarUrl,
                contentDescription = null,
                modifier = Modifier.padding(start = ROW_PADDING),
            )
            Column(modifier = Modifier.weight(1f).padding(ROW_PADDING)) {
                EmojiText(
                    text = author.actorName(),
                    emojis = EmojiSet(author.emojis),
                    color = WiredTheme.colors.foreground,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = author.handle.toString(),
                    color = WiredTheme.colors.dim,
                    style = MaterialTheme.typography.labelMedium,
                )
                FollowRequestAnswer(answer = answer, onAnswer = onAnswer)
            }
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}
