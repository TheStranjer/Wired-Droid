package zone.thewired.droid.core.protocol.signin

/** What a sign-in asks the server for. */
public enum class SignInAccess {
    /** Reading, posting, following and push: what every account needs. */
    Standard,

    /** [Standard] plus the server's admin API, for staff. */
    Admin,
}
