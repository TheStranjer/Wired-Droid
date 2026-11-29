package zone.thewired.droid.core.protocol

import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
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
}
