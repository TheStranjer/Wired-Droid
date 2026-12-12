package zone.thewired.droid.feature.admin.users

import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.feature.admin.R

/** The label of each action. */
internal val ACTION_LABELS: Map<AdminUserAction, Int> =
    mapOf(
        AdminUserAction.Activate to R.string.admin_user_action_activate,
        AdminUserAction.Deactivate to R.string.admin_user_action_deactivate,
        AdminUserAction.Approve to R.string.admin_user_action_approve,
        AdminUserAction.Reject to R.string.admin_user_action_reject,
        AdminUserAction.ConfirmEmail to R.string.admin_user_action_confirm_email,
        AdminUserAction.ResendConfirmation to R.string.admin_user_action_resend_confirmation,
        AdminUserAction.Suggest to R.string.admin_user_action_suggest,
        AdminUserAction.Unsuggest to R.string.admin_user_action_unsuggest,
        AdminUserAction.ForcePasswordReset to R.string.admin_user_action_force_password_reset,
        AdminUserAction.DisableMfa to R.string.admin_user_action_disable_mfa,
        AdminUserAction.GrantModerator to R.string.admin_user_action_grant_moderator,
        AdminUserAction.RevokeModerator to R.string.admin_user_action_revoke_moderator,
        AdminUserAction.GrantAdmin to R.string.admin_user_action_grant_admin,
        AdminUserAction.RevokeAdmin to R.string.admin_user_action_revoke_admin,
        AdminUserAction.Suspend to R.string.admin_user_action_suspend,
        AdminUserAction.Unsuspend to R.string.admin_user_action_unsuspend,
        AdminUserAction.Limit to R.string.admin_user_action_limit,
        AdminUserAction.Unlimit to R.string.admin_user_action_unlimit,
        AdminUserAction.DisableLogin to R.string.admin_user_action_disable_login,
        AdminUserAction.EnableLogin to R.string.admin_user_action_enable_login,
        AdminUserAction.Sensitize to R.string.admin_user_action_sensitize,
        AdminUserAction.Unsensitize to R.string.admin_user_action_unsensitize,
        AdminUserAction.Delete to R.string.admin_user_action_delete,
    )

/** The label of each policy. */
internal val POLICY_LABELS: Map<AdminPolicy, Int> =
    mapOf(
        AdminPolicy.ForceSensitiveMedia to R.string.admin_user_policy_force_sensitive,
        AdminPolicy.StripMedia to R.string.admin_user_policy_strip_media,
        AdminPolicy.ForceUnlisted to R.string.admin_user_policy_force_unlisted,
        AdminPolicy.Sandbox to R.string.admin_user_policy_sandbox,
        AdminPolicy.DisableRemoteSubscription to R.string.admin_user_policy_disable_remote,
        AdminPolicy.DisableAnySubscription to R.string.admin_user_policy_disable_any,
        AdminPolicy.Quarantine to R.string.admin_user_policy_quarantine,
    )

/** Actions heavy enough to ask first. */
internal val CONFIRMED_ACTIONS: Set<AdminUserAction> =
    setOf(
        AdminUserAction.Deactivate,
        AdminUserAction.Reject,
        AdminUserAction.ForcePasswordReset,
        AdminUserAction.DisableMfa,
        AdminUserAction.GrantAdmin,
        AdminUserAction.RevokeAdmin,
        AdminUserAction.Suspend,
        AdminUserAction.DisableLogin,
        AdminUserAction.Delete,
    )
