package zone.thewired.droid.feature.admin

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.signin.PendingSignIn
import zone.thewired.droid.core.data.signin.PendingSignInStore
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.AdminAccess
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn

/** Fakes of what the admin sign-in talks to. */
internal object AdminAccessTestDoubles {
    /** The address a scripted admin sign-in asks to open. */
    const val AUTHORIZE_URL = "https://example.social/oauth/authorize?state=s"

    private val protocol = ProtocolId("proto")
    private val server = ServerAddress("example.social")
    private val state =
        SignInState(protocol = protocol, server = server, redirectUri = "app://oauth", values = emptyMap())

    /** A signed-in account on the sample server, whose token was granted [adminAccess]. */
    fun account(adminAccess: AdminAccess = AdminAccess.NotGranted): StoredAccount =
        StoredAccount(
            key = AccountKey(protocol, server, "1"),
            handle = Handle("lain", "example.social"),
            displayName = "Lain",
            avatarUrl = null,
            capabilities = Capabilities.NONE,
            limits = ServerLimits.DEFAULT,
            adminAccess = adminAccess,
        )

    /** Accounts held in memory; [active] is the active one, which a test may change. */
    class FakeAccounts(
        initial: StoredAccount?,
    ) : AccountRepository {
        val active = MutableStateFlow(initial)

        override val accounts: Flow<List<StoredAccount>> = active.map { listOfNotNull(it) }

        override val activeAccount: Flow<StoredAccount?> = active

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) = Unit

        override suspend fun remove(key: AccountKey) = Unit

        override suspend fun setActive(key: AccountKey) = Unit
    }

    /** A sign-in flow that answers a start with [started], once [gate] completes when there is one. */
    class ScriptedFlow : SignInFlow {
        var started: Outcome<SignInStart> = Outcome.Success(SignInStart(AUTHORIZE_URL, state))
        var gate: CompletableDeferred<Unit>? = null

        /** What each start asked for, oldest first. */
        val accesses = mutableListOf<SignInAccess>()

        override suspend fun start(
            server: ServerAddress,
            redirectUri: String,
            access: SignInAccess,
        ): Outcome<SignInStart> {
            accesses += access
            gate?.await()
            return started
        }

        override suspend fun finish(
            state: SignInState,
            callbackUri: String,
        ): Outcome<SignedIn> = Outcome.Failure(SessionError.Unauthorized)
    }

    /** An adapter that signs in through [signIn]. */
    private class FlowAdapter(
        override val signIn: SignInFlow,
    ) : ProtocolAdapter {
        override val id = protocol

        override suspend fun detect(server: ServerAddress): Detection =
            Detection.Unsupported(id, UnsupportedReason.Unreachable(server.host))

        override fun openSession(
            account: AccountKey,
            token: String,
            capabilities: Capabilities,
        ): AccountSession = error("No session in these tests")
    }

    /** A pending sign-in store that keeps nothing. */
    private object NoPendingStore : PendingSignInStore {
        override suspend fun save(pending: PendingSignIn) = Unit

        override suspend fun load(): PendingSignIn? = null

        override suspend fun clear() = Unit
    }

    /** A view model over [accounts], whose sign-ins go through [flow], logging to [log]. */
    fun viewModel(
        accounts: AccountRepository,
        flow: SignInFlow,
        log: LogSink,
    ): AdminAccessViewModel =
        AdminAccessViewModel(
            accounts = accounts,
            coordinator =
                SignInCoordinator(
                    registry = ProtocolRegistry(setOf(FlowAdapter(flow))),
                    accounts = accounts,
                    pending = NoPendingStore,
                    redirectUri = "app://oauth",
                ),
            log = log,
        )
}
