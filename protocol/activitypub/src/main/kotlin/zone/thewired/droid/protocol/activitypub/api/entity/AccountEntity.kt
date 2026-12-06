package zone.thewired.droid.protocol.activitypub.api.entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An account as the Mastodon API describes it. */
@Serializable
internal data class AccountEntity(
    /** The server's identifier for the account. */
    val id: String,
    /** The local part of the handle. */
    val username: String,
    /** The handle: `username` for local accounts, `username@domain` for remote ones. */
    val acct: String,
    /** The full `user@domain` handle; Pleroma-dialect servers send it, Mastodon leaves it out. */
    val fqn: String = "",
    /** The display name; empty when unset. */
    @SerialName("display_name") val displayName: String = "",
    /** Whether follows need approval. */
    @SerialName("locked") val isLocked: Boolean = false,
    /** Whether the account is automated. */
    @SerialName("bot") val isBot: Boolean = false,
    /** The avatar's URL; empty when unset. */
    val avatar: String = "",
    /** The still avatar's URL; empty when unset. */
    @SerialName("avatar_static") val avatarStatic: String = "",
    /** The header image's URL; empty when unset. */
    val header: String = "",
    /** The biography, as HTML. */
    val note: String = "",
    /** The URL of the account's profile page. */
    val url: String = "",
    /** When the account was created (ISO 8601); empty when unknown. */
    @SerialName("created_at") val createdAt: String = "",
    /** How many accounts follow this one. */
    @SerialName("followers_count") val followersCount: Int = 0,
    /** How many accounts this one follows. */
    @SerialName("following_count") val followingCount: Int = 0,
    /** How many statuses this account posted. */
    @SerialName("statuses_count") val statusesCount: Int = 0,
    /** The custom emoji used in the display name and bio. */
    val emojis: List<EmojiEntity> = emptyList(),
    /** The profile fields. */
    val fields: List<FieldEntity> = emptyList(),
    /** The plain-text source of the profile; only the signed-in account's own answers carry it. */
    val source: AccountSourceEntity? = null,
    /** The Pleroma-dialect extension block; absent on Mastodon. */
    @SerialName("pleroma") val pleroma: PleromaAccountEntity? = null,
)
