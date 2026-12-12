package zone.thewired.droid.core.protocol.admin

/** Something staff can do to an account; which ones apply depends on the account and the server. */
public enum class AdminUserAction {
    /** Lets a deactivated account sign in and post again. */
    Activate,

    /** Stops the account from signing in and posting until it is activated again. */
    Deactivate,

    /** Lets a sign-up in. */
    Approve,

    /** Turns down a sign-up, deleting it. */
    Reject,

    /** Marks the account's email as confirmed. */
    ConfirmEmail,

    /** Sends the email confirmation message again. */
    ResendConfirmation,

    /** Suggests the account to newcomers. */
    Suggest,

    /** Stops suggesting the account to newcomers. */
    Unsuggest,

    /** Makes the account choose a new password. */
    ForcePasswordReset,

    /** Turns two-factor sign-in off for the account. */
    DisableMfa,

    /** Makes the account a moderator. */
    GrantModerator,

    /** Takes the moderator role away. */
    RevokeModerator,

    /** Makes the account an administrator. */
    GrantAdmin,

    /** Takes the administrator role away. */
    RevokeAdmin,

    /** Suspends the account. */
    Suspend,

    /** Lifts the account's suspension. */
    Unsuspend,

    /** Hides the account from people who do not follow it (silence). */
    Limit,

    /** Lifts the account's limit. */
    Unlimit,

    /** Stops the account from signing in. */
    DisableLogin,

    /** Lets the account sign in again. */
    EnableLogin,

    /** Marks all of the account's media sensitive. */
    Sensitize,

    /** Stops marking all of the account's media sensitive. */
    Unsensitize,

    /** Deletes the account and its posts. */
    Delete,
}
