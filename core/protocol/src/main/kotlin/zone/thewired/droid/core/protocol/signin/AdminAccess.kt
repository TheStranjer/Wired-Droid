package zone.thewired.droid.core.protocol.signin

/** Whether an account's token may use the server's admin API. */
public enum class AdminAccess {
    /** Not known: the account signed in with an older app version, or the server did not say what it granted. */
    Unknown,

    /** The token holds the admin scopes. */
    Granted,

    /** The token was not given the admin scopes. */
    NotGranted,
}
