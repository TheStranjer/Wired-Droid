package zone.thewired.droid.core.data.signin

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.signin.SignInDoubles.MemoryPendingStore
import zone.thewired.droid.core.data.signin.SignInDoubles.ScriptedAdapter
import zone.thewired.droid.core.data.signin.SignInDoubles.ScriptedFlow
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInStart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SignInCoordinatorTest {
    private val flow = ScriptedFlow()
    private val adapter = ScriptedAdapter(signIn = flow)
    private val accounts = MemoryAccountRepository()
    private val pending = MemoryPendingStore()
    private val savedCredentials = mutableListOf<Pair<AccountKey, String>>()

    /** An account on the sample server, already signed in, with limits unlike a fresh detection's. */
    private val signedInAccount =
        StoredAccount(
            key = SignInDoubles.signedIn.account,
            handle = SignInDoubles.signedIn.author.handle,
            displayName = "Alice",
            avatarUrl = null,
            capabilities = SignInDoubles.capabilities,
            limits = SignInDoubles.limits.copy(maxCharacters = 5_000),
        )

    private fun coordinator(vararg adapters: ScriptedAdapter = arrayOf(adapter)) =
        SignInCoordinator(
            registry = ProtocolRegistry(adapters.toSet()),
            accounts = accounts,
            pending = pending,
            redirectUri = "app://oauth",
            credentials = ClientCredentialsSink { account, value -> savedCredentials += account to value },
        )

    private fun unreachable(
        name: String,
        detail: String,
    ) = ScriptedAdapter(name, Detection.Unsupported(ProtocolId(name), UnsupportedReason.Unreachable(detail)))

    @Test
    fun `begin with a supported server opens the browser and saves the pending sign in`() =
        runTest {
            val result = coordinator().begin(SignInDoubles.server)
            assertEquals(BeginResult.OpenBrowser("https://example.social/authorize"), result)
            assertEquals(listOf(SignInDoubles.server to "app://oauth"), flow.startedWith)
            assertEquals(SignInDoubles.pending, pending.current)
        }

    @Test
    fun `begin signs in to the server detection delegates to`() =
        runTest {
            val delegated = ServerAddress("fedi.example.social")
            adapter.detection = SignInDoubles.supported(adapter.id, delegated)
            flow.started =
                Outcome.Success(
                    SignInStart("https://fedi.example.social/authorize", SignInDoubles.state.copy(server = delegated)),
                )
            val result = coordinator().begin(ServerAddress("example.social"))
            assertEquals(BeginResult.OpenBrowser("https://fedi.example.social/authorize"), result)
            assertEquals(listOf(delegated to "app://oauth"), flow.startedWith)
            assertEquals(delegated, assertNotNull(pending.current).state.server)
        }

    @Test
    fun `begin uses the first supported detection`() =
        runTest {
            val broken = unreachable("broken", "x")
            val other = ScriptedFlow()
            val second = ScriptedAdapter("second", signIn = other)
            val result = coordinator(broken, adapter, second).begin(SignInDoubles.server)
            assertEquals(BeginResult.OpenBrowser("https://example.social/authorize"), result)
            assertEquals(1, flow.startedWith.size)
            assertEquals(0, other.startedWith.size)
        }

    @Test
    fun `begin reports every reason when all detections are unsupported`() =
        runTest {
            val reason = UnsupportedReason.Unreachable("down")
            adapter.detection = Detection.Unsupported(adapter.id, reason)
            val other = unreachable("other", "also")
            val result = coordinator(adapter, other).begin(SignInDoubles.server)
            assertEquals(
                BeginResult.Unsupported(listOf(reason, UnsupportedReason.Unreachable("also"))),
                result,
            )
            assertEquals(null, pending.current)
        }

    @Test
    fun `begin reports the failure when starting fails and saves nothing`() =
        runTest {
            flow.started = SignInDoubles.failure
            assertEquals(BeginResult.Failed(SessionError.Unauthorized), coordinator().begin(SignInDoubles.server))
            assertEquals(null, pending.current)
        }

    @Test
    fun `begin fails when the detecting protocol is not registered under its id`() =
        runTest {
            adapter.detection = SignInDoubles.supported(ProtocolId("ghost"))
            assertEquals(
                BeginResult.Failed(SessionError.Unsupported(null)),
                coordinator().begin(SignInDoubles.server),
            )
        }

    @Test
    fun `begin asks for standard access`() =
        runTest {
            val result = coordinator().begin(SignInDoubles.server)
            assertEquals(BeginResult.OpenBrowser("https://example.social/authorize"), result)
            assertEquals(listOf(SignInAccess.Standard), flow.accesses)
        }

    @Test
    fun `beginAdmin asks the account's server for admin access and saves the pending sign in`() =
        runTest {
            val result = coordinator().beginAdmin(signedInAccount)
            assertEquals(BeginResult.OpenBrowser("https://example.social/authorize"), result)
            assertEquals(listOf(SignInDoubles.server to "app://oauth"), flow.startedWith)
            assertEquals(listOf(SignInAccess.Admin), flow.accesses)
            assertEquals(SignInDoubles.pending.copy(limits = signedInAccount.limits), pending.current)
        }

    @Test
    fun `beginAdmin fails when the account's protocol has no adapter`() =
        runTest {
            val gone = signedInAccount.copy(key = signedInAccount.key.copy(protocol = ProtocolId("gone")))
            assertEquals(BeginResult.Failed(SessionError.Unsupported(null)), coordinator().beginAdmin(gone))
            assertEquals(null, pending.current)
        }

    @Test
    fun `beginAdmin reports the failure when starting fails and saves nothing`() =
        runTest {
            flow.started = SignInDoubles.failure
            val result = coordinator().beginAdmin(signedInAccount)
            assertEquals(BeginResult.Failed(SessionError.Unauthorized), result)
            assertEquals(null, pending.current)
        }

    @Test
    fun `complete stores the admin access the flow returned`() =
        runTest {
            pending.current = SignInDoubles.pending
            flow.finished = Outcome.Success(SignInDoubles.signedIn.copy(adminAccess = AdminAccess.Granted))
            val result = coordinator().complete("app://oauth?code=c")
            val stored = accounts.accounts.first().single()
            assertEquals(CompleteResult.Done(stored), result)
            assertEquals(AdminAccess.Granted, stored.adminAccess)
        }

    @Test
    fun `complete stores the account with the pending capabilities and limits and clears pending`() =
        runTest {
            pending.current = SignInDoubles.pending
            val result = coordinator().complete("app://oauth?code=c")
            val expected =
                StoredAccount(
                    key = SignInDoubles.signedIn.account,
                    handle = SignInDoubles.signedIn.author.handle,
                    displayName = "Alice",
                    avatarUrl = "https://example.social/a.png",
                    capabilities = SignInDoubles.capabilities,
                    limits = SignInDoubles.limits,
                )
            assertEquals(CompleteResult.Done(expected), result)
            assertEquals(listOf(expected), accounts.accounts.first())
            assertEquals(listOf(SignInDoubles.state to "app://oauth?code=c"), flow.finishedWith)
            assertEquals(null, pending.current)
            assertEquals(1, pending.clears)
        }

    @Test
    fun `complete reports the failure, stores nothing and clears pending`() =
        runTest {
            pending.current = SignInDoubles.pending
            flow.finished = SignInDoubles.failure
            val result = coordinator().complete("app://oauth?error=x")
            assertEquals(CompleteResult.Failed(SessionError.Unauthorized), result)
            assertEquals(emptyList(), accounts.accounts.first())
            assertTrue(savedCredentials.isEmpty())
            assertEquals(null, pending.current)
            assertEquals(1, pending.clears)
        }

    @Test
    fun `complete keeps the client credentials of the sign-in`() =
        runTest {
            pending.current = SignInDoubles.pending
            flow.finished = Outcome.Success(SignInDoubles.signedIn.copy(clientCredentials = "creds"))
            assertTrue(coordinator().complete("app://oauth?code=c") is CompleteResult.Done)
            assertEquals(listOf(SignInDoubles.signedIn.account to "creds"), savedCredentials)
        }

    @Test
    fun `complete without client credentials keeps none`() =
        runTest {
            pending.current = SignInDoubles.pending
            assertTrue(coordinator().complete("app://oauth?code=c") is CompleteResult.Done)
            assertTrue(savedCredentials.isEmpty())
        }

    @Test
    fun `complete fails and clears pending when its protocol is gone`() =
        runTest {
            val gone = SignInDoubles.state.copy(protocol = ProtocolId("gone"))
            pending.current = SignInDoubles.pending.copy(state = gone)
            assertEquals(CompleteResult.Failed(SessionError.Unsupported(null)), coordinator().complete("app://oauth"))
            assertEquals(1, pending.clears)
        }

    @Test
    fun `complete with nothing pending does nothing`() =
        runTest {
            assertEquals(CompleteResult.NothingPending, coordinator().complete("app://oauth?code=c"))
            assertEquals(0, flow.finishedWith.size)
            assertEquals(0, pending.clears)
        }
}
