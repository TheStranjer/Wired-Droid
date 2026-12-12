package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import zone.thewired.droid.core.protocol.admin.AdminUserAction

/** The request each Pleroma-dialect action sends; actions missing here do not exist in the dialect. */
internal val PLEROMA_USER_CALLS: Map<AdminUserAction, PleromaUserCall> =
    mapOf(
        AdminUserAction.Activate to PleromaUserCall(method = HttpMethod.Patch, path = "/activate"),
        AdminUserAction.Deactivate to PleromaUserCall(method = HttpMethod.Patch, path = "/deactivate"),
        AdminUserAction.Approve to PleromaUserCall(method = HttpMethod.Patch, path = "/approve"),
        AdminUserAction.ConfirmEmail to PleromaUserCall(method = HttpMethod.Patch, path = "/confirm_email"),
        AdminUserAction.ResendConfirmation to
            PleromaUserCall(method = HttpMethod.Patch, path = "/resend_confirmation_email"),
        AdminUserAction.Suggest to PleromaUserCall(method = HttpMethod.Patch, path = "/suggest"),
        AdminUserAction.Unsuggest to PleromaUserCall(method = HttpMethod.Patch, path = "/unsuggest"),
        AdminUserAction.ForcePasswordReset to
            PleromaUserCall(method = HttpMethod.Patch, path = "/force_password_reset"),
        AdminUserAction.DisableMfa to
            PleromaUserCall(method = HttpMethod.Put, path = "/disable_mfa", isSingleNickname = true),
        AdminUserAction.GrantModerator to
            PleromaUserCall(method = HttpMethod.Post, path = "/permission_group/moderator"),
        AdminUserAction.RevokeModerator to
            PleromaUserCall(method = HttpMethod.Delete, path = "/permission_group/moderator"),
        AdminUserAction.GrantAdmin to PleromaUserCall(method = HttpMethod.Post, path = "/permission_group/admin"),
        AdminUserAction.RevokeAdmin to PleromaUserCall(method = HttpMethod.Delete, path = "/permission_group/admin"),
        AdminUserAction.Delete to PleromaUserCall(method = HttpMethod.Delete, path = ""),
    )
