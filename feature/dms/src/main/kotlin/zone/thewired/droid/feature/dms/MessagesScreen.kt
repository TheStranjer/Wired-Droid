package zone.thewired.droid.feature.dms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import zone.thewired.droid.core.designsystem.component.GlyphButton
import zone.thewired.droid.core.designsystem.component.GlyphDivider
import zone.thewired.droid.core.designsystem.component.ScreenHeader
import zone.thewired.droid.core.designsystem.icon.Glyph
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
 * The private messages: the screen's header, a row with the section glyphs (where the server has both
 * conversations and chats) and the new-message glyph, then the shown list, all scrolling together and pulled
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

/**
 * The header row: the section glyphs, conversations and chats, where the server has chats, then a bar and the
 * new-message glyph at the far right. Without chats the row holds only the new-message glyph.
 */
@Composable
private fun MessagesHeader(
    state: MessagesUiState,
    actions: MessagesActions,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = HEADER_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.hasChats) {
            SectionSwitcher(section = state.section, onSelectSection = actions.onSelectSection)
        }
        Spacer(modifier = Modifier.weight(1f))
        if (state.hasChats) {
            GlyphDivider()
        }
        GlyphButton(
            glyph = Glyph.Compose,
            label = stringResource(R.string.dms_new),
            onClick = actions.onNewMessage,
        )
    }
}

/** Two glyphs, conversations and chats, with the shown section lit. */
@Composable
private fun SectionSwitcher(
    section: MessagesSection,
    onSelectSection: (MessagesSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        GlyphButton(
            glyph = Glyph.VisibilityDirect,
            label = stringResource(R.string.dms_conversations),
            onClick = { onSelectSection(MessagesSection.Conversations) },
            isActive = section == MessagesSection.Conversations,
        )
        GlyphButton(
            glyph = Glyph.Messages,
            label = stringResource(R.string.dms_chats),
            onClick = { onSelectSection(MessagesSection.Chats) },
            isActive = section == MessagesSection.Chats,
        )
    }
}
