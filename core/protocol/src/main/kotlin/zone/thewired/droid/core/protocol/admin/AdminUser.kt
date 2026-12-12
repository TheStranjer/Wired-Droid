package zone.thewired.droid.core.protocol.admin

import zone.thewired.droid.core.model.Author
import kotlin.time.Instant

/** An account as server staff see it. */
public data class AdminUser(
    /** The server's id for the account. */
    val id: String,
    /** The name admin calls use: `alice` for a local account, `alice@host` for a remote one. */
    val nickname: String,
    /** The handle, display name and avatar, as posts show them. */
    val author: Author,
    /** The sign-up email, for local accounts the server reveals it for. */
    val email: String?,
    /** Whether the account belongs to this server. */
    val isLocal: Boolean,
    /** Whether the account is in use; false when deactivated or suspended. */
    val isActive: Boolean,
    /** Whether the email is confirmed. */
    val isConfirmed: Boolean,
    /** Whether the sign-up was approved. */
    val isApproved: Boolean,
    /** Whether the server suggests the account to newcomers. */
    val isSuggested: Boolean,
    /** Whether the account is an administrator. */
    val isAdmin: Boolean,
    /** Whether the account is a moderator. */
    val isModerator: Boolean,
    /** Whether the account is limited: hidden from people who do not follow it. */
    val isSilenced: Boolean,
    /** Whether the account cannot sign in. */
    val isLoginDisabled: Boolean,
    /** Whether all its media is forced sensitive. */
    val isSensitized: Boolean,
    /** The moderation policies on the account. */
    val policies: Set<AdminPolicy>,
    /** What the person wrote when signing up. */
    val registrationReason: String?,
    /** When the account was created. */
    val createdAt: Instant,
)
