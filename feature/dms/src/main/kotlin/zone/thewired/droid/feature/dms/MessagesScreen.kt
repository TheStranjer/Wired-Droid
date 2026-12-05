package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.ui.list.TabReselectEffect
import zone.thewired.droid.core.ui.post.RefreshBannerReveal
import zone.thewired.droid.core.ui.post.pagedListFooter
import zone.thewired.droid.core.ui.post.pagedListRefreshBanner
import kotlin.time.Instant

/** The space beside the header's content. */
private val HEADER_PADDING = 12.dp

/** The key of the header row. */
private const val HEADER_KEY = "wired:dms:header"

/** The key and content type of the screen's header item. */
private const val SCREEN_HEADER_KEY = "wired:dms:screen-header"

/**
 * The private messages: the screen's header, a row with the new-message button and, where the server has
 * both, the switch between conversations and chats, then the shown list, all scrolling together and pulled
 * down to refresh. [now] is a parameter so the caller decides when ages tick. Tapping the messages tab again
 * scrolls to the top and refreshes the shown list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessagesScreen(
    state: MessagesUiState,
    conversations: LazyPagingItems<ConversationSummary>,
    chats: LazyPagingItems<Chat>,
    now: Instant,
    actions: MessagesActions,
    modifier: Modifier = Modifier,
) {
    val isChats = state.section == MessagesSection.Chats
    val shown: LazyPagingItems<*> = if (isChats) chats else conversations
    val listState = rememberLazyListState()
    RefreshBannerReveal(items = shown, listState = listState)
    val refreshShown = { if (isChats) chats.refresh() else conversations.refresh() }
    TabReselectEffect(listState = listState, onReselect = refreshShown)
    PullToRefreshBox(
        isRefreshing = shown.loadState.refresh is LoadState.Loading && shown.itemCount > 0,
        onRefresh = refreshShown,
        modifier = modifier.fillMaxSize().background(WiredTheme.colors.background),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            item(key = SCREEN_HEADER_KEY, contentType = SCREEN_HEADER_KEY) {
                ScreenHeader(title = stringResource(R.string.dms_header))
            }
            item(key = HEADER_KEY, contentType = HEADER_KEY) {
                MessagesHeader(state = state, actions = actions)
            }
            if (isChats) {
                pagedListRefreshBanner(chats)
                chatItems(chats = chats, now = now, onOpenChat = actions.onOpenChat)
                pagedListFooter(chats)
            } else {
                pagedListRefreshBanner(conversations)
                conversationItems(conversations = conversations, now = now, onOpenThread = actions.onOpenThread)
                pagedListFooter(conversations)
            }
        }
    }
}

/** The new-message button, then the section switch where there are chats, scrolling sideways when too wide. */
@Composable
private fun MessagesHeader(
    state: MessagesUiState,
    actions: MessagesActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = HEADER_PADDING),
        horizontalArrangement = Arrangement.spacedBy(HEADER_PADDING),
    ) {
        BracketButton(label = stringResource(R.string.dms_new), onClick = actions.onNewMessage)
        if (state.hasChats) {
            SectionSwitcher(section = state.section, onSelectSection = actions.onSelectSection)
        }
    }
}

/** Two buttons, conversations and chats, with the shown section highlighted. */
@Composable
private fun SectionSwitcher(
    section: MessagesSection,
    onSelectSection: (MessagesSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(HEADER_PADDING)) {
        BracketButton(
            label = stringResource(R.string.dms_conversations),
            onClick = { onSelectSection(MessagesSection.Conversations) },
            isActive = section == MessagesSection.Conversations,
        )
        BracketButton(
            label = stringResource(R.string.dms_chats),
            onClick = { onSelectSection(MessagesSection.Chats) },
            isActive = section == MessagesSection.Chats,
        )
    }
}
