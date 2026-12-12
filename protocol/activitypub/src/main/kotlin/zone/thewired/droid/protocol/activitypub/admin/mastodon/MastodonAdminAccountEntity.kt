package zone.thewired.droid.protocol.activitypub.admin.mastodon

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrEpoch
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor

/** An account as Mastodon's admin API sends it. */
@Serializable
internal data class MastodonAdminAccountEntity(
    /** The server's identifier for the account. */
    val id: String,
    /** The local part of the handle. */
    val username: String = "",
    /** The account's server, or null for a local account. */
    val domain: String? = null,
    /** When the account was created (ISO 8601). */
    @SerialName("created_at") val createdAt: String? = null,
    /** The account's email address; only local accounts have one. */
    val email: String? = null,
    /** The account's role, or null when the server sends none. */
    val role: MastodonRoleEntity? = null,
    /** Whether the email address is confirmed. */
    @SerialName("confirmed") val isConfirmed: Boolean = true,
    /** Whether the account is suspended. */
    @SerialName("suspended") val isSuspended: Boolean = false,
    /** Whether the account is limited. */
    @SerialName("silenced") val isSilenced: Boolean = false,
    /** Whether the account's media is marked sensitive. */
    @SerialName("sensitized") val isSensitized: Boolean = false,
    /** Whether the account may not sign in. */
    @SerialName("disabled") val isDisabled: Boolean = false,
    /** Whether the registration is approved. */
    @SerialName("approved") val isApproved: Boolean = true,
    /** Why the account asked to join. */
    @SerialName("invite_request") val inviteRequest: String? = null,
    /** The account as everyone sees it. */
    val account: AccountEntity,
)

/** This admin account as staff see it; [localHost] completes local handles. */
internal fun MastodonAdminAccountEntity.toAdminUser(localHost: String): AdminUser =
    AdminUser(
        id = id,
        nickname = domain?.let { "$username@$it" } ?: username,
        author = account.toAuthor(localHost),
        email = email,
        isLocal = domain == null,
        isActive = !isSuspended,
        isConfirmed = isConfirmed,
        isApproved = isApproved,
        // Mastodon's admin API has no suggestions toggle and no tag policies.
        isSuggested = false,
        isAdmin = role.isAdministrator,
        isModerator = role.isModeratorRole,
        isSilenced = isSilenced,
        isLoginDisabled = isDisabled,
        isSensitized = isSensitized,
        policies = emptySet(),
        registrationReason = inviteRequest,
        createdAt = parseInstantOrEpoch(createdAt),
    )
