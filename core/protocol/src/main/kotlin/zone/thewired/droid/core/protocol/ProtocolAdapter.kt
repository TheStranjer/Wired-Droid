package zone.thewired.droid.core.protocol

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.signin.SignInFlow

/**
 * One wire protocol, plugged in through this interface (decision 3).
 *
 * Core and feature code only ever see adapters through [ProtocolRegistry];
 * each protocol module implements one adapter and `:app` registers it.
 */
public interface ProtocolAdapter {
    /** The protocol's identifier, unique in the registry. */
    public val id: ProtocolId

    /** How a user signs in to a server of this protocol (decision 7). */
    public val signIn: SignInFlow

    /** Probes [server] and reports whether, and with what capabilities, it speaks this protocol. */
    public suspend fun detect(server: ServerAddress): Detection

    /**
     * Opens the session of the signed-in [account], which talks to its server with [token].
     *
     * The token never leaves the session: no area hands it out, logs it or puts it in an error.
     * [capabilities] are what [detect] reported for the account's server.
     */
    public fun openSession(
        account: AccountKey,
        token: String,
        capabilities: Capabilities,
    ): AccountSession
}
