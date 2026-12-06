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
    /** The status this one quotes, when the server sends it. */
    val quote: StatusEntity? = null,
    /** The id of the quoted status, which can be present when [quote] is not. */
    @SerialName("quote_id") val quoteId: String? = null,
    /** Whether the reader may see the quoted status. */
    @SerialName("quote_visible") val isQuoteVisible: Boolean = true,
    /** How many statuses quote it, in the Pleroma dialect; absent on servers that don't send it. */
    @SerialName("quotes_count") val quotesCount: Int? = null,
    /** The `acct` of the account the status replies to, if any. */
    @SerialName("in_reply_to_account_acct") val inReplyToAccountAcct: String? = null,
)
