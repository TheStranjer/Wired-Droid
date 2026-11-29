package zone.thewired.droid.core.protocol.signin

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author

/**
 * A finished sign-in: the account and the secret that lets the app act as it.
 */
public data class SignedIn(
    /** The account that signed in. */
    val account: AccountKey,
    /** How the account shows up to others. */
    val author: Author,
    /** The access token; a secret, kept only in the encrypted token store. */
    val token: String,
)
