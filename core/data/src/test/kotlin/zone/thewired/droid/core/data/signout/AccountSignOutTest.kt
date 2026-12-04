package zone.thewired.droid.core.data.signout

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AccountSignOutTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val alice = account("1")
    private val accounts = MemoryAccountRepository()
    private val tokens = RecordingTokenStore()
    private val adapter = FakeAdapter()
    private val session = FakeAccountSession(alice.key)
    private val lines = mutableListOf<String>()
    private val log =
        LogSink { level, tag, message ->
            lines += message
            diagnostics.log.log(level, tag, message)
        }

    private suspend fun addAlice() {
        accounts.add(alice, "t")
        tokens.save(alice.key, "t")
        tokens.saveClientCredentials(alice.key, "c")
    }

    private fun TestScope.signOuts(
        steps: Set<SignOutStep> = emptySet(),
        repository: AccountRepository = accounts,
        sessions: SessionProvider = SessionProvider { session },
        registry: ProtocolRegistry = ProtocolRegistry(setOf(adapter)),
    ): AccountSignOut =
        AccountSignOut(
            accounts = repository,
            sessions = sessions,
            tokens = tokens,
            registry = registry,
            steps = steps,
            scope = backgroundScope,
            log = log,
        )

    private suspend fun remaining(): List<AccountKey> = accounts.accounts.first().map { it.key }

    @Test
    fun `runs the steps, revokes, then forgets the account`() =
        runTest {
            addAlice()
            val order = mutableListOf<String>()
            val given = mutableListOf<AccountSession?>()
            val step =
                SignOutStep { _, stepSession ->
                    order += "step"
                    given += stepSession
                }
            adapter.onRevoke = { order += "revoke" }
            // Inside the wrapper, `accounts` names the repository's own flow.
            val memory = accounts
            val repository =
                object : AccountRepository by memory {
                    override suspend fun remove(key: AccountKey) {
                        order += "remove"
                        memory.remove(key)
                    }
                }

            signOuts(steps = setOf(step), repository = repository).signOut(alice.key).join()

            assertEquals(listOf("step", "revoke", "remove"), order)
            assertEquals(listOf(Triple<ServerAddress, String, String?>(alice.key.server, "t", "c")), adapter.revoked)
            assertEquals(listOf<AccountSession?>(session), given)
            assertTrue("token revoked" in lines)
        }

    @Test
    fun `a step that hangs is given up after ten seconds`() =
        runTest {
            addAlice()
            val step = SignOutStep { _, _ -> awaitCancellation() }

            val _ = signOuts(steps = setOf(step)).signOut(alice.key)
            advanceTimeBy(10.seconds)
            runCurrent()

            assertEquals(emptyList(), remaining())
            assertTrue("a sign-out step timed out" in lines)
        }

    @Test
    fun `a failed revoke still forgets the account`() =
        runTest {
            addAlice()
            adapter.revokeAnswer = Outcome.Failure(SessionError.Server(400, "x"))

            signOuts().signOut(alice.key).join()

            assertEquals(emptyList(), remaining())
            assertTrue("revoke failed: Server" in lines)
        }

    @Test
    fun `a revoke that hangs is given up`() =
        runTest {
            addAlice()
            adapter.revokeGate = CompletableDeferred()

            val _ = signOuts().signOut(alice.key)
            advanceTimeBy(10.seconds)
            runCurrent()

            assertEquals(emptyList(), remaining())
            assertTrue("revoke timed out" in lines)
        }

    @Test
    fun `an account without a token is forgotten without a revoke`() =
        runTest {
            accounts.add(alice, "t")

            signOuts().signOut(alice.key).join()

            assertEquals(emptyList(), remaining())
            assertTrue(adapter.revoked.isEmpty())
            assertTrue("no token to revoke" in lines)
        }

    @Test
    fun `an account of an unknown protocol is forgotten without a revoke`() =
        runTest {
            addAlice()

            signOuts(registry = ProtocolRegistry(emptySet())).signOut(alice.key).join()

            assertEquals(emptyList(), remaining())
            assertTrue(adapter.revoked.isEmpty())
            assertTrue("no protocol to revoke with" in lines)
        }

    @Test
    fun `steps get no session when the account has none`() =
        runTest {
            addAlice()
            val given = mutableListOf<AccountSession?>()
            val step = SignOutStep { _, stepSession -> given += stepSession }

            signOuts(steps = setOf(step), sessions = SessionProvider { null }).signOut(alice.key).join()

            assertNull(given.single())
        }
}
