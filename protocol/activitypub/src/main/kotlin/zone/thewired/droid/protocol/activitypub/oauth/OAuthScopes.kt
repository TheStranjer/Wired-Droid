package zone.thewired.droid.protocol.activitypub.oauth

import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess

/** The OAuth scopes the app registers with and asks for, and what a server's answer says it granted. */
internal object OAuthScopes {
    /** What the app is registered with: the admin scopes too, so that a later admin sign-in can use the same app. */
    const val REGISTERED_SCOPES = "read write follow push admin:read admin:write"

    /** What every sign-in needs; a token that lacks the admin scopes can still approve a request for these. */
    const val STANDARD_SCOPES = "read write follow push"

    /** What a staff member's admin sign-in asks for. */
    const val ADMIN_SCOPES = REGISTERED_SCOPES

    /** The one scope that covers the whole admin API. */
    private const val WHOLE_ADMIN_SCOPE = "admin"

    /** The scopes that together cover the admin API as well as [WHOLE_ADMIN_SCOPE] does. */
    private val ADMIN_READ_WRITE = listOf("admin:read", "admin:write")

    /** The scopes a sign-in for [access] asks for. */
    fun requestedFor(access: SignInAccess): String =
        when (access) {
            SignInAccess.Standard -> STANDARD_SCOPES
            SignInAccess.Admin -> ADMIN_SCOPES
        }

    /** The scopes a pending sign-in asked for, as [stored] with it; one stored without any gets the standard ones. */
    fun requestedIn(stored: String?): String = stored ?: STANDARD_SCOPES

    /**
     * Whether a token may use the admin API, when the sign-in asked for [requested] and the server said it granted
     * [granted], or said nothing (null).
     */
    fun adminAccess(
        requested: String,
        granted: String?,
    ): AdminAccess =
        when {
            requested == STANDARD_SCOPES -> AdminAccess.NotGranted
            granted == null -> AdminAccess.Unknown
            coversAdmin(granted) -> AdminAccess.Granted
            else -> AdminAccess.NotGranted
        }

    /** Whether the space-separated scopes in [granted] cover the admin API. */
    private fun coversAdmin(granted: String): Boolean {
        val words = granted.split(' ').toSet()
        return WHOLE_ADMIN_SCOPE in words || words.containsAll(ADMIN_READ_WRITE)
    }
}
