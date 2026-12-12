package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A status (post) as the Mastodon API describes it. */
@Serializable
internal data class StatusEntity(
    /** The server's identifier for the status. */
    val id: String,
    /** The status's ActivityPub URI; empty when the server leaves it out. */
    val uri: String = "",
    /** The URL of the status's page, if any. */
    val url: String? = null,
    /** When the status was posted (ISO 8601). */
    @SerialName("created_at") val createdAt: String,
    /** When the status was last edited (ISO 8601), or null when it never was. */
    @SerialName("edited_at") val editedAt: String? = null,
    /** The author. */
    val account: AccountEntity,
    /** The body, as HTML. */
    val content: String = "",
    /** The content warning; empty when there is none. */
    @SerialName("spoiler_text") val spoilerText: String = "",
    /** Whether the media is marked sensitive. */
    @SerialName("sensitive") val isSensitive: Boolean = false,
    /** Who may see the status: `public`, `unlisted`, `private` or `direct`. */
    val visibility: String = "public",
    /** The attached media. */
    @SerialName("media_attachments") val mediaAttachments: List<MediaEntity> = emptyList(),
    /** The attached poll, if any. */
    val poll: PollEntity? = null,
    /** The accounts mentioned. */
    val mentions: List<MentionEntity> = emptyList(),
    /** The hashtags used. */
    val tags: List<TagEntity> = emptyList(),
    /** The custom emoji used in the content. */
    val emojis: List<EmojiEntity> = emptyList(),
    /** The identifier of the status this one replies to, if any. */
    @SerialName("in_reply_to_id") val inReplyToId: String? = null,
    /** The identifier of the author of the status this one replies to, if any. */
    @SerialName("in_reply_to_account_id") val inReplyToAccountId: String? = null,
    /** How many replies it got. */
    @SerialName("replies_count") val repliesCount: Int = 0,
    /** How many times it was boosted. */
    @SerialName("reblogs_count") val reblogsCount: Int = 0,
    /** How many times it was favourited. */
    @SerialName("favourites_count") val favouritesCount: Int = 0,
    /** How many statuses quote it, in Mastodon's shape; absent on servers that don't send it. */
    @SerialName("quotes_count") val quotesCount: Int? = null,
    /** Whether the signed-in account favourited it. */
    @SerialName("favourited") val isFavourited: Boolean = false,
    /** Whether the signed-in account boosted it. */
    @SerialName("reblogged") val isReblogged: Boolean = false,
    /** Whether the signed-in account bookmarked it. */
    @SerialName("bookmarked") val isBookmarked: Boolean = false,
    /** Whether the reader pinned it; only sent for the reader's own statuses. */
    @SerialName("pinned") val isPinned: Boolean = false,
    /** The boosted status when this one is a boost wrapper, if any. */
    val reblog: StatusEntity? = null,
    /** What the status quotes, in Mastodon's shape; absent on servers that don't send it. */
    val quote: QuoteEntity? = null,
    /** The preview card of the link the status carries, or null. */
    val card: CardEntity? = null,
    /** The reader's filters that match the status; absent on servers that do not apply filters themselves. */
    val filtered: List<FilterResultEntity> = emptyList(),
    /** The Pleroma-dialect extension block; absent on Mastodon. */
    val pleroma: PleromaStatusEntity? = null,
    /** Wired's extension block; absent on other servers and outside the Connected timeline. */
    val wired: WiredStatusEntity? = null,
)
