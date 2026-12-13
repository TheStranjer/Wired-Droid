package zone.thewired.droid.feature.admin.emoji

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.ErrorBanner
import zone.thewired.droid.core.designsystem.component.PromptHeader
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.protocol.admin.AdminPackEmoji
import zone.thewired.droid.core.ui.post.label
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.feature.admin.R

/** The space at the sides of the emoji heading and around the empty message. */
private val SCREEN_PADDING = 16.dp

/** The key of the row that says the pack has no emoji. */
private const val EMPTY_KEY = "wired:admin-emoji-pack:empty"

/** The key of the delete button's row, which keeps its open question while emoji arrive above it. */
private const val DELETE_KEY = "wired:admin-emoji-pack:delete"

/** One emoji pack: its metadata, a way to add emoji, its [emoji] page by page, and a way to delete it. */
@Composable
public fun EmojiPackScreen(
    packName: String,
    state: EmojiPackUiState,
    fields: EmojiPackFields,
    emoji: LazyPagingItems<AdminPackEmoji>,
    actions: EmojiPackActions,
    modifier: Modifier = Modifier,
    account: String? = null,
) {
    Column(modifier = modifier.fillMaxSize().background(WiredTheme.colors.background).safeDrawingPadding()) {
        ScreenHeader(title = packName, onBack = actions.onBack, account = account)
        PackContents(
            packName = packName,
            state = state,
            fields = fields,
            emoji = emoji,
            actions = actions,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Everything under the header, as one list. A problem or error that arrives scrolls the list up to show it. */
@Composable
private fun PackContents(
    packName: String,
    state: EmojiPackUiState,
    fields: EmojiPackFields,
    emoji: LazyPagingItems<AdminPackEmoji>,
    actions: EmojiPackActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // The list keeps its place, which would leave a message that arrives later above what is shown.
    LaunchedEffect(state.problem, state.error) {
        if (state.problem != null || state.error != null) listState.scrollToItem(index = 0)
    }
    LazyColumn(modifier = modifier.fillMaxWidth(), state = listState) {
        item { EmojiPackErrors(state = state, actions = actions) }
        item { PackAbout(state = state, fields = fields, actions = actions) }
        item { AddEmojiRow(newShortcode = fields.newShortcode, isBusy = state.isBusy, onPick = actions.onAddEmoji) }
        emojiSection(emoji = emoji, isBusy = state.isBusy, actions = actions)
        item(key = DELETE_KEY) {
            DeletePackButton(packName = packName, isBusy = state.isBusy, onDelete = actions.onDeletePack)
        }
    }
}

/** What the app found wrong or, when nothing, what went wrong on the server; draws nothing when all is well. */
@Composable
private fun EmojiPackErrors(
    state: EmojiPackUiState,
    actions: EmojiPackActions,
    modifier: Modifier = Modifier,
) {
    val problem = state.problem
    Column(modifier = modifier) {
        if (problem != null) {
            ErrorBanner(message = stringResource(problem.messageRes()), onDismiss = actions.onDismissError)
        } else {
            state.error?.let { error ->
                ErrorBanner(
                    message = error.label(),
                    onDismiss = actions.onDismissError,
                    onRetry = actions.onRetry.takeIf { state.pack == null },
                    retryLabel = stringResource(R.string.admin_report_retry),
                )
            }
        }
    }
}

/** The heading of the emoji, the [emoji] themselves, then how their paging is going or that there are none. */
private fun LazyListScope.emojiSection(
    emoji: LazyPagingItems<AdminPackEmoji>,
    isBusy: Boolean,
    actions: EmojiPackActions,
) {
    item {
        PromptHeader(
            title = stringResource(R.string.admin_emoji_list),
            modifier = Modifier.padding(horizontal = SCREEN_PADDING),
        )
    }
    items(count = emoji.itemCount, key = emoji.itemKey { it.shortcode }) { index ->
        emoji[index]?.let {
            EmojiRow(emoji = it, isBusy = isBusy, onRename = actions.onRename, onDelete = actions.onDeleteEmoji)
        }
    }
    // The shared footer has an empty message of its own, so an empty pack gets only this one.
    if (emoji.loadState.refresh is LoadState.NotLoading && emoji.itemCount == 0) {
        item(key = EMPTY_KEY) {
            Text(
                text = stringResource(R.string.admin_emoji_none),
                modifier = Modifier.padding(SCREEN_PADDING),
                color = WiredTheme.colors.dim,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        pagedListFooter(emoji)
    }
}
