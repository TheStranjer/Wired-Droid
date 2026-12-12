package zone.thewired.droid.feature.admin.users

import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.session.SessionError

/** What an account's admin page shows. */
public data class UserUiState(
    /** The account and what can be done to it, once loaded. */
    val detail: AdminUserDetail? = null,
    /** Whether the account is being loaded. */
    val isLoading: Boolean = true,
    /** Whether an action is on its way; the page disables its buttons meanwhile. */
    val isBusy: Boolean = false,
    /** Whether the account was deleted or its sign-up rejected from this page. */
    val isGone: Boolean = false,
    /** What went wrong last, until dismissed. */
    val error: SessionError? = null,
)
