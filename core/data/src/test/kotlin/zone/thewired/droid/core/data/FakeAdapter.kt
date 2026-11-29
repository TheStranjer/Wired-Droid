package zone.thewired.droid.core.data

import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import zone.thewired.droid.core.testing.FakeAccountSession

/** An adapter for the protocol [name] that opens fake sessions and counts them. */
internal class FakeAdapter(
    name: String = "proto",
) : ProtocolAdapter {
    var opened = 0
    var lastCapabilities: Capabilities? = null
    var lastToken: String? = null

    override val id = ProtocolId(name)

    override val signIn: SignInFlow =
        object : SignInFlow {
            override suspend fun start(
                server: ServerAddress,
                redirectUri: String,
            ): Outcome<SignInStart> = Outcome.Failure(SessionError.Unauthorized)

            override suspend fun finish(
                state: SignInState,
                callbackUri: String,
            ): Outcome<SignedIn> = Outcome.Failure(SessionError.Unauthorized)
        }

    override suspend fun detect(server: ServerAddress): Detection =
        Detection.Unsupported(id, UnsupportedReason.Unreachable(server.host))

    override fun openSession(
        account: AccountKey,
        token: String,
        capabilities: Capabilities,
    ): AccountSession {
        opened += 1
        lastCapabilities = capabilities
        lastToken = token
        return FakeAccountSession(account, capabilities)
    }
}
