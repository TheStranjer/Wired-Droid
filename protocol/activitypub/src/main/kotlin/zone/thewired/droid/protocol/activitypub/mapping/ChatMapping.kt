package zone.thewired.droid.protocol.activitypub.mapping

import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.protocol.activitypub.api.entity.ChatEntity
import zone.thewired.droid.protocol.activitypub.api.entity.ChatMessageEntity

/** Maps this chat message to a [ChatMessage]; a message with only an attachment gets empty content. */
internal fun ChatMessageEntity.toChatMessage(): ChatMessage =
    ChatMessage(
        id = id,
        chatId = chatId,
        authorId = accountId,
        content = content.orEmpty(),
        createdAt = parseInstantOrEpoch(createdAt),
        attachment = attachment?.toMedia(),
        emojis = emojis.map { it.toCustomEmoji() },
        isUnread = isUnread,
    )

/** Maps this chat to a [Chat]; an unparseable update time becomes the epoch. */
internal fun ChatEntity.toChat(localHost: String): Chat =
    Chat(
        id = id,
        participant = account.toAuthor(localHost),
        lastMessage = lastMessage?.toChatMessage(),
        unreadCount = unread,
        updatedAt = parseInstantOrEpoch(updatedAt),
    )
