package zone.thewired.droid.feature.dms

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import zone.thewired.droid.core.designsystem.component.Avatar
import zone.thewired.droid.core.designsystem.component.RelativeTime
import zone.thewired.droid.core.designsystem.theme.WiredTheme
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import kotlin.time.Instant

/** The most lines of excerpt a row shows. */
private const val EXCERPT_LINES = 2

/** The space around a row's content. */
private val ROW_PADDING = 12.dp

/** The gap between the parts of a row. */
private val ROW_GAP = 8.dp

/** The width of the divider under a row. */
private val DIVIDER_THICKNESS = 1.dp

/** The space around the number in the unread badge. */
private val BADGE_PADDING = 4.dp

/** The width of the line around the unread badge. */
private val BADGE_BORDER = 1.dp

/** Adds a row for each of [chats]; a tap on one calls [onOpenChat] with the chat's id. */
internal fun LazyListScope.chatItems(
    chats: LazyPagingItems<Chat>,
    now: Instant,
    onOpenChat: (chatId: String) -> Unit,
) {
    items(count = chats.itemCount, key = chats.itemKey { it.id }) { index ->
        chats[index]?.let { ChatRow(chat = it, now = now, onOpenChat = onOpenChat) }
    }
}

/**
 * One chat: the other account's avatar, name and handle, an excerpt of the newest message (or the word
 * for an attachment when that is all it has), how many messages are unread and how long ago the chat changed.
 */
@Composable
internal fun ChatRow(
    chat: Chat,
    now: Instant,
    onOpenChat: (chatId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val attachmentLabel = stringResource(R.string.dms_attachment)
    val message = chat.lastMessage
    val excerpt =
        remember(key1 = message?.content, key2 = attachmentLabel) {
            message?.let { last ->
                val emojis = last.emojis.associate { emoji -> emoji.shortcode to emoji.url }
                excerptOf(last.content, emojis).ifEmpty { if (last.attachment != null) attachmentLabel else "" }
            }
        }
    val participantEmojis = remember(chat.participant.emojis) { EmojiSet(chat.participant.emojis) }
    Column(modifier = modifier.fillMaxWidth().clickable { onOpenChat(chat.id) }) {
        Row(
            modifier = Modifier.padding(ROW_PADDING),
            horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
        ) {
            Avatar(url = chat.participant.avatarUrl, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                EmojiText(
                    text = chat.participant.shownName(),
                    emojis = participantEmojis,
                    color = WiredTheme.colors.foreground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = chat.participant.handle.toString(),
                    color = WiredTheme.colors.dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                )
                if (!excerpt.isNullOrEmpty()) {
                    Text(
                        text = excerpt,
                        color = WiredTheme.colors.foreground,
                        maxLines = EXCERPT_LINES,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                RelativeTime(then = chat.updatedAt, now = now)
                if (chat.unreadCount > 0) UnreadBadge(count = chat.unreadCount)
            }
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** The accent-bordered number of messages [count] that are unread. */
@Composable
private fun UnreadBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val description = pluralStringResource(R.plurals.dms_unread_count, count, count)
    Text(
        text = count.toString(),
        modifier =
            modifier
                .border(width = BADGE_BORDER, color = WiredTheme.colors.accent)
                .padding(horizontal = BADGE_PADDING)
                .semantics { contentDescription = description },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelMedium,
    )
}
