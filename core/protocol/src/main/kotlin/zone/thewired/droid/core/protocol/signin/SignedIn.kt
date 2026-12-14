package zone.thewired.droid.core.protocol.signin

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author

/**
 * A finished sign-in: the account and the secret that lets the app act as it.
 *
 * Never log or print it: [token] and [clientCredentials] are secrets.
 */
public data class SignedIn(
    /** The account that signed in. */
    val account: AccountKey,
    /** How the account shows up to others. */
    val author: Author,
    /** The access token; a secret, kept only in the encrypted token store. */
    val token: String,
    /**
     * The credentials of the app on the account's server, in a form only the account's protocol reads; a secret
     * like [token]. Null when the protocol has none. Needed to revoke [token] later.
     */
    val clientCredentials: String? = null,
    /** Whether [token] may use the server's admin API. */
    val adminAccess: AdminAccess = AdminAccess.Unknown,
)
