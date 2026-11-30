package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.BracketButton
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.ui.post.pagedListFooter
import kotlin.time.Instant

/** The space beside the header's content. */
private val HEADER_PADDING = 12.dp

/** The key of the header row. */
private const val HEADER_KEY = "wired:dms:header"

/**
 * The private messages: a header that switches between conversations and chats where the server has
 * both, then the shown list, pulled down to refresh. [now] is a parameter so the caller decides when ages tick.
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
    val refresh = if (isChats) chats.loadState.refresh else conversations.loadState.refresh
    PullToRefreshBox(
        isRefreshing = refresh is LoadState.Loading,
        onRefresh = { if (isChats) chats.refresh() else conversations.refresh() },
        modifier = modifier.fillMaxSize().background(WiredTheme.colors.background),
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (state.hasChats) {
                item(key = HEADER_KEY, contentType = HEADER_KEY) {
                    SectionSwitcher(section = state.section, onSelectSection = actions.onSelectSection)
                }
            }
            if (isChats) {
                chatItems(chats = chats, now = now, onOpenChat = actions.onOpenChat)
                pagedListFooter(chats)
            } else {
                conversationItems(conversations = conversations, now = now, onOpenThread = actions.onOpenThread)
                pagedListFooter(conversations)
            }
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
    Row(
        modifier = modifier.padding(horizontal = HEADER_PADDING),
        horizontalArrangement = Arrangement.spacedBy(HEADER_PADDING),
    ) {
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
