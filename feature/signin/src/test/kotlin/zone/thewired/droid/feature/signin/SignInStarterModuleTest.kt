package zone.thewired.droid.feature.signin

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.signin.BeginResult
import zone.thewired.droid.core.data.signin.PendingSignIn
import zone.thewired.droid.core.data.signin.PendingSignInStore
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.UnsupportedReason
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

class SignInStarterModuleTest {
    private val server = ServerAddress("example.social")

    /** A protocol that finds every server unreachable. */
    private val adapter =
        object : ProtocolAdapter {
            override val id = ProtocolId("proto")
            override val signIn =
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
            ): AccountSession = error("No session in this test")
        }

    private val accounts =
        object : AccountRepository {
            override val accounts = MutableStateFlow(emptyList<StoredAccount>())
            override val activeAccount = MutableStateFlow<StoredAccount?>(null)

            override suspend fun add(
                account: StoredAccount,
                token: String,
            ) = Unit

            override suspend fun remove(key: AccountKey) = Unit

            override suspend fun setActive(key: AccountKey) = Unit
        }

    private val pending =
        object : PendingSignInStore {
            override suspend fun save(pending: PendingSignIn) = Unit

            override suspend fun load(): PendingSignIn? = null

            override suspend fun clear() = Unit
        }

    @Test
    fun `the starter it provides begins the sign in through the coordinator`() =
        runTest {
            val coordinator =
                SignInCoordinator(
                    registry = ProtocolRegistry(setOf(adapter)),
                    accounts = accounts,
                    pending = pending,
                    redirectUri = "app://oauth",
                )
            val result = SignInStarterModule.signInStarter(coordinator).begin(server)
            assertEquals(BeginResult.Unsupported(listOf(UnsupportedReason.Unreachable("example.social"))), result)
        }
}
