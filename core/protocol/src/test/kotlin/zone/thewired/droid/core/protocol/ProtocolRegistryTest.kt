package zone.thewired.droid.core.protocol

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class ProtocolRegistryTest {
    private class FakeAdapter(
        name: String,
    ) : ProtocolAdapter {
        override val id = ProtocolId(name)

        override val signIn: SignInFlow =
            object : SignInFlow {
                override suspend fun start(
                    server: ServerAddress,
                    redirectUri: String,
                    access: SignInAccess,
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
        ): AccountSession = error("The registry never opens sessions")
    }

    private val alpha = FakeAdapter("alpha")
    private val beta = FakeAdapter("beta")
    private val server = ServerAddress("example.social")

    @Test
    fun `looks adapters up by id`() {
        val registry = ProtocolRegistry(setOf(alpha, beta))
        assertSame(beta, registry.adapter(ProtocolId("beta")))
        assertNull(registry.adapter(ProtocolId("gamma")))
        assertEquals(setOf(alpha.id, beta.id), registry.ids)
    }

    @Test
    fun `refuses two adapters with one id`() {
        assertFailsWith<IllegalArgumentException> { ProtocolRegistry(setOf(alpha, FakeAdapter("alpha"))) }
    }

    @Test
    fun `detect asks every adapter in registration order`() =
        runTest {
            val results = ProtocolRegistry(setOf(alpha, beta)).detect(server)
            assertEquals(listOf(alpha.id, beta.id), results.map { it.protocol })
        }
}
