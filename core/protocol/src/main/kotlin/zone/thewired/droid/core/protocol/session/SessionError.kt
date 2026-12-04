package zone.thewired.droid.core.protocol.session

import zone.thewired.droid.core.protocol.Capability

/**
 * Why a call on an [AccountSession] failed.
 */
public sealed interface SessionError {
    /** The server could not be reached or the connection broke. */
    public data class Network(
        /** What went wrong, for logs; never shown as is. */
        val detail: String,
    ) : SessionError

    /** The server refused the account's credentials (HTTP 401): the user must sign in again. */
    public data object Unauthorized : SessionError

    /** The server knows the account but refuses this action (HTTP 403); signing in again does not help. */
    public data object Forbidden : SessionError

    /** The thing asked for does not exist, or the account may not see it. */
    public data object NotFound : SessionError

    /** The server cannot do this. */
    public data class Unsupported(
        /** The missing capability, or null when none names it. */
        val capability: Capability?,
    ) : SessionError

    /** The server answered with an error. */
    public data class Server(
        /** The HTTP status code. */
        val status: Int,
        /** The server's error message; may be empty. */
        val message: String,
    ) : SessionError

    /** The server asks the client to slow down. */
    public data class RateLimited(
        /** How long to wait before trying again, or null when the server did not say. */
        val retryAfterSeconds: Long?,
    ) : SessionError
}
