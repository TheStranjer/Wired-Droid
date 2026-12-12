package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An account as the Pleroma-dialect admin API sends it, in user lists and inside reports. */
@Serializable
internal data class PleromaAdminAccountEntity(
    /** The server's id for the account. */
    val id: String,
    /** The name admin calls use: `alice` when local, `alice@host` when remote. */
    val nickname: String = "",
    /** The display name; empty when unset. */
    @SerialName("display_name") val displayName: String = "",
    /** The avatar's URL, or null when there is none. */
    val avatar: String? = null,
    /** The sign-up email, when the server reveals it. */
    val email: String? = null,
    /** Whether the account belongs to this server. */
    @SerialName("local") val isLocal: Boolean = true,
    /** Whether the account is not deactivated. */
    @SerialName("is_active") val isActive: Boolean = true,
    /** Whether the email is confirmed. */
    @SerialName("is_confirmed") val isConfirmed: Boolean = true,
    /** Whether the sign-up was approved. */
    @SerialName("is_approved") val isApproved: Boolean = true,
    /** Whether the server suggests the account. */
    @SerialName("is_suggested") val isSuggested: Boolean = false,
    /** The account's staff roles. */
    val roles: PleromaAdminRolesEntity = PleromaAdminRolesEntity(),
    /** The account's tags, the moderation policies among them. */
    val tags: List<String> = emptyList(),
    /** What the person wrote when signing up. */
    @SerialName("registration_reason") val registrationReason: String? = null,
    /** The kind of ActivityPub actor. */
    @SerialName("actor_type") val actorType: String = "Person",
    /** When the account was created (ISO 8601). */
    @SerialName("created_at") val createdAt: String? = null,
)

/** The staff roles in an admin account. */
@Serializable
internal data class PleromaAdminRolesEntity(
    /** Whether the account is an administrator. */
    @SerialName("admin") val isAdmin: Boolean = false,
    /** Whether the account is a moderator. */
    @SerialName("moderator") val isModerator: Boolean = false,
)
