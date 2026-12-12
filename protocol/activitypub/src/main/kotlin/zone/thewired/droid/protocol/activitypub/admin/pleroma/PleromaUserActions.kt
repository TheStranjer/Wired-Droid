package zone.thewired.droid.protocol.activitypub.admin.pleroma

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail

/** The policies only local accounts can have. */
private val LOCAL_ONLY_POLICIES =
    setOf(AdminPolicy.DisableRemoteSubscription, AdminPolicy.DisableAnySubscription, AdminPolicy.Quarantine)

/**
 * What staff can do to [user] on a Pleroma-dialect server, in the order PleromaFE's moderation menu offers it:
 * (de)activate; confirm and resend for an unconfirmed email; approve a local sign-up; (un)suggest; for local
 * accounts force a password reset and disable two-factor sign-in, and for active local ones grant or revoke the
 * moderator and admin roles; delete last.
 */
internal fun pleromaActions(user: AdminUser): List<AdminUserAction> =
    buildList {
        add(if (user.isActive) AdminUserAction.Deactivate else AdminUserAction.Activate)
        addAll(confirmationActions(user))
        if (!user.isApproved && user.isLocal) add(AdminUserAction.Approve)
        add(if (user.isSuggested) AdminUserAction.Unsuggest else AdminUserAction.Suggest)
        addAll(localActions(user))
        add(AdminUserAction.Delete)
    }

/** Confirm and resend, for an account whose email is not confirmed. */
private fun confirmationActions(user: AdminUser): List<AdminUserAction> =
    if (user.isConfirmed) emptyList() else listOf(AdminUserAction.ConfirmEmail, AdminUserAction.ResendConfirmation)

/** What only local accounts allow: credentials, and the staff roles while active. */
private fun localActions(user: AdminUser): List<AdminUserAction> {
    if (!user.isLocal) return emptyList()
    val credentials = listOf(AdminUserAction.ForcePasswordReset, AdminUserAction.DisableMfa)
    if (!user.isActive) return credentials
    return credentials +
        listOf(
            if (user.isModerator) AdminUserAction.RevokeModerator else AdminUserAction.GrantModerator,
            if (user.isAdmin) AdminUserAction.RevokeAdmin else AdminUserAction.GrantAdmin,
        )
}

/**
 * The policies a Pleroma-dialect server can set on [user]: every one, but the subscription and quarantine ones
 * only on local accounts.
 */
internal fun pleromaPolicies(user: AdminUser): List<AdminPolicy> =
    AdminPolicy.entries.filter { user.isLocal || it !in LOCAL_ONLY_POLICIES }

/** [user] with what can be done to it on a Pleroma-dialect server. */
internal fun pleromaDetail(user: AdminUser): AdminUserDetail =
    AdminUserDetail(user = user, actions = pleromaActions(user), policies = pleromaPolicies(user))
