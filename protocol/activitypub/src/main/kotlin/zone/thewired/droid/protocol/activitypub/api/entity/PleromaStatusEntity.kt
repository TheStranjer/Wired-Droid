package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The Pleroma-dialect extension block of a status; only the keys this client reads. */
@Serializable
internal data class PleromaStatusEntity(
    /** The emoji reactions on the status. */
    @SerialName("emoji_reactions") val emojiReactions: List<EmojiReactionEntity> = emptyList(),
    /** Whether the status was posted on the server the client is signed in to. */
    @SerialName("local") val isLocal: Boolean = false,
)
