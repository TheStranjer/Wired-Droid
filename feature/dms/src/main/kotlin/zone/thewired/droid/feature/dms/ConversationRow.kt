package zone.thewired.droid.feature.dms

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
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.ui.text.EmojiSet
import zone.thewired.droid.core.ui.text.EmojiText
import kotlin.time.Instant

/** The most participants whose avatars a row shows. */
private const val MAX_AVATARS = 3

/** The most lines of excerpt a row shows. */
private const val EXCERPT_LINES = 2

/** The space around a row's content. */
private val ROW_PADDING = 12.dp

/** The gap between the parts of a row. */
private val ROW_GAP = 8.dp

/** The gap between avatars. */
private val AVATAR_GAP = 4.dp

/** The side of an avatar in a row. */
private val AVATAR_SIZE = 32.dp

/** The width of the divider under a row. */
private val DIVIDER_THICKNESS = 1.dp

/** The glyph that marks a conversation with unread posts. */
private const val UNREAD_GLYPH = "●"

/** What to call [this] author: the display name, or the handle when there is none. */
internal fun Author.shownName(): String = displayName.ifBlank { handle.toString() }

/** Adds a row for each of [conversations]; a tap on one with a last post calls [onOpenThread] with that post's id. */
internal fun LazyListScope.conversationItems(
    conversations: LazyPagingItems<ConversationSummary>,
    now: Instant,
    onOpenThread: (postId: String) -> Unit,
) {
    items(count = conversations.itemCount, key = conversations.itemKey { it.id }) { index ->
        conversations[index]?.let { ConversationRow(conversation = it, now = now, onOpenThread = onOpenThread) }
    }
}

/**
 * One conversation: the avatars and names of its participants, an excerpt of its last post, how long
 * ago that was and a marker when it has unread posts. Without a last post the row cannot be tapped.
 */
@Composable
internal fun ConversationRow(
    conversation: ConversationSummary,
    now: Instant,
    onOpenThread: (postId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastPost = conversation.lastPost
    val excerpt =
        remember(lastPost?.content) {
            lastPost?.let { excerptOf(it.content, it.emojis.associate { emoji -> emoji.shortcode to emoji.url }) }
        }
    val participantEmojis =
        remember(conversation.participants) { EmojiSet(conversation.participants.flatMap { it.emojis }) }
    val tap = if (lastPost == null) modifier else modifier.clickable { onOpenThread(lastPost.id) }
    Column(modifier = tap.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(ROW_PADDING),
            horizontalArrangement = Arrangement.spacedBy(ROW_GAP),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(AVATAR_GAP)) {
                conversation.participants.take(MAX_AVATARS).forEach {
                    Avatar(url = it.avatarUrl, contentDescription = null, size = AVATAR_SIZE)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                EmojiText(
                    text = conversation.participants.joinToString(separator = ", ") { it.shownName() },
                    emojis = participantEmojis,
                    color = WiredTheme.colors.foreground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (!excerpt.isNullOrEmpty()) {
                    Text(
                        text = excerpt,
                        color = WiredTheme.colors.dim,
                        maxLines = EXCERPT_LINES,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                lastPost?.let { RelativeTime(then = it.createdAt, now = now) }
                if (conversation.isUnread) UnreadMarker()
            }
        }
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = WiredTheme.colors.borderIdle)
    }
}

/** The accent dot that says a conversation has unread posts. */
@Composable
private fun UnreadMarker(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.dms_unread)
    Text(
        text = UNREAD_GLYPH,
        modifier = modifier.semantics { contentDescription = description },
        color = WiredTheme.colors.accent,
        style = MaterialTheme.typography.labelLarge,
    )
}
