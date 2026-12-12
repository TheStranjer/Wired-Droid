package zone.thewired.droid.protocol.activitypub.admin.mastodon

import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail

/**
 * What staff can do to [user] on Mastodon: suspend or unsuspend; approve or reject a waiting sign-up; limit or
 * unlimit; for local accounts disable or enable sign-in; force media sensitive or stop; delete once suspended.
 */
internal fun mastodonActions(user: AdminUser): List<AdminUserAction> =
    buildList {
        add(if (user.isActive) AdminUserAction.Suspend else AdminUserAction.Unsuspend)
        if (!user.isApproved) addAll(listOf(AdminUserAction.Approve, AdminUserAction.Reject))
        add(if (user.isSilenced) AdminUserAction.Unlimit else AdminUserAction.Limit)
        addAll(signInActions(user))
        add(if (user.isSensitized) AdminUserAction.Unsensitize else AdminUserAction.Sensitize)
        if (!user.isActive) add(AdminUserAction.Delete)
    }

/** Disable or enable sign-in, which only local accounts have. */
private fun signInActions(user: AdminUser): List<AdminUserAction> =
    when {
        !user.isLocal -> emptyList()
        user.isLoginDisabled -> listOf(AdminUserAction.EnableLogin)
        else -> listOf(AdminUserAction.DisableLogin)
    }

/** [user] with what can be done to it on Mastodon, which has no tag policies. */
internal fun mastodonDetail(user: AdminUser): AdminUserDetail =
    AdminUserDetail(user = user, actions = mastodonActions(user), policies = emptyList())

/** The request of each action Mastodon has; actions missing here are not Mastodon's. */
internal val MASTODON_USER_CALLS: Map<AdminUserAction, MastodonUserCall> =
    mapOf(
        AdminUserAction.Suspend to MastodonUserCall.Action(type = "suspend"),
        AdminUserAction.Unsuspend to MastodonUserCall.Post(path = "unsuspend"),
        AdminUserAction.Approve to MastodonUserCall.Post(path = "approve"),
        AdminUserAction.Reject to MastodonUserCall.Post(path = "reject"),
        AdminUserAction.Limit to MastodonUserCall.Action(type = "silence"),
        AdminUserAction.Unlimit to MastodonUserCall.Post(path = "unsilence"),
        AdminUserAction.DisableLogin to MastodonUserCall.Action(type = "disable"),
        AdminUserAction.EnableLogin to MastodonUserCall.Post(path = "enable"),
        AdminUserAction.Sensitize to MastodonUserCall.Action(type = "sensitive"),
        AdminUserAction.Unsensitize to MastodonUserCall.Post(path = "unsensitive"),
        AdminUserAction.Delete to MastodonUserCall.Remove,
    )

/** Actions after which the account no longer exists. */
internal val MASTODON_REMOVING = setOf(AdminUserAction.Reject, AdminUserAction.Delete)
