package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A direct-message conversation as the Mastodon API describes it. */
@Serializable
internal data class ConversationEntity(
    /** The server's identifier for the conversation. */
    val id: String,
    /** The other participants. */
    val accounts: List<AccountEntity> = emptyList(),
    /** The newest message, or null when there is none. */
    @SerialName("last_status") val lastStatus: StatusEntity? = null,
    /** Whether the conversation has messages the signed-in account has not read. */
    @SerialName("unread") val isUnread: Boolean = false,
)
