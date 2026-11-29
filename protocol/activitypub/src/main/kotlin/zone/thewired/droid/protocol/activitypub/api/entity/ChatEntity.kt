package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A Pleroma-dialect chat between the signed-in account and one other account. */
@Serializable
internal data class ChatEntity(
    /** The server's identifier for the chat. */
    val id: String,
    /** The other participant. */
    val account: AccountEntity,
    /** How many messages the signed-in account has not read. */
    val unread: Int = 0,
    /** When the chat last changed (ISO 8601). */
    @SerialName("updated_at") val updatedAt: String,
    /** The newest message, or null when the chat is empty. */
    @SerialName("last_message") val lastMessage: ChatMessageEntity? = null,
)
