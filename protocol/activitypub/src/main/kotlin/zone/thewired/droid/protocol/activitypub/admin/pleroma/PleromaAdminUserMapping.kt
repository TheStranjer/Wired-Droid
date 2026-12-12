package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.protocol.activitypub.mapping.handleFromAcct
import zone.thewired.droid.protocol.activitypub.mapping.parseInstantOrEpoch

/** The tag Pleroma's tag policy uses for each moderation policy. */
internal val PLEROMA_POLICY_TAGS: Map<AdminPolicy, String> =
    mapOf(
        AdminPolicy.ForceSensitiveMedia to "mrf_tag:media-force-nsfw",
        AdminPolicy.StripMedia to "mrf_tag:media-strip",
        AdminPolicy.ForceUnlisted to "mrf_tag:force-unlisted",
        AdminPolicy.Sandbox to "mrf_tag:sandbox",
        AdminPolicy.DisableRemoteSubscription to "mrf_tag:disable-remote-subscription",
        AdminPolicy.DisableAnySubscription to "mrf_tag:disable-any-subscription",
        AdminPolicy.Quarantine to "mrf_tag:quarantine",
    )

/** Actor types of automated accounts. */
private val BOT_TYPES = setOf("Service", "Application")

/** This admin account as staff see it; [localHost] completes the handles of local accounts. */
internal fun PleromaAdminAccountEntity.toAdminUser(localHost: String): AdminUser {
    val handle = handleFromAcct(acct = nickname, username = nickname.substringBefore('@'), localHost = localHost)
    return AdminUser(
        id = id,
        nickname = nickname,
        author =
            Author(
                id = id,
                handle = handle,
                displayName = displayName,
                avatarUrl = avatar,
                emojis = emptyList(),
                isBot = actorType in BOT_TYPES,
                isLocked = false,
            ),
        email = email,
        isLocal = isLocal,
        isActive = isActive,
        isConfirmed = isConfirmed,
        isApproved = isApproved,
        isSuggested = isSuggested,
        isAdmin = roles.isAdmin,
        isModerator = roles.isModerator,
        // The dialect has no such account states; it uses policies instead.
        isSilenced = false,
        isLoginDisabled = false,
        isSensitized = false,
        policies = PLEROMA_POLICY_TAGS.filterValues { it in tags }.keys,
        registrationReason = registrationReason,
        createdAt = parseInstantOrEpoch(createdAt),
    )
}
