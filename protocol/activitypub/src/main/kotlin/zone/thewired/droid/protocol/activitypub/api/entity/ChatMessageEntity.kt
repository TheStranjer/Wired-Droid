package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A message in a Pleroma-dialect chat. */
@Serializable
internal data class ChatMessageEntity(
    /** The server's identifier for the message. */
    val id: String,
    /** The identifier of the chat the message belongs to. */
    @SerialName("chat_id") val chatId: String,
    /** The identifier of the account that sent the message. */
    @SerialName("account_id") val accountId: String,
    /** The text, or null when the message is only an attachment. */
    val content: String? = null,
    /** When the message was sent (ISO 8601). */
    @SerialName("created_at") val createdAt: String,
    /** The attached media, if any. */
    val attachment: MediaEntity? = null,
    /** The custom emoji used in the content. */
    val emojis: List<EmojiEntity> = emptyList(),
    /** Whether the signed-in account has not read the message yet. */
    @SerialName("unread") val isUnread: Boolean = false,
)
