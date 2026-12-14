package zone.thewired.droid.signin

import zone.thewired.droid.TestDoubles.FakeAccountRepository
import zone.thewired.droid.core.data.signin.PendingSignIn
import zone.thewired.droid.core.data.signin.PendingSignInStore
import zone.thewired.droid.core.data.signin.SignInCoordinator
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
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
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn

/** Shared fakes and sample values of the sign-in tests. */
internal object SignInTestDoubles {
    val protocol = ProtocolId("proto")
    val server = ServerAddress("example.social")
    val state = SignInState(protocol = protocol, server = server, redirectUri = "app://oauth", values = emptyMap())
    val signedIn =
        SignedIn(
            account = AccountKey(protocol, server, "7"),
            author =
                Author(
                    id = "7",
                    handle = Handle("alice", "example.social"),
                    displayName = "Alice",
                    avatarUrl = null,
                    emojis = emptyList(),
                    isBot = false,
                    isLocked = false,
                ),
            token = "access-token",
        )

    /**
     * A sign-in flow that answers a start with [started], signs in as [signedIn] and records the addresses it was
     * finished with.
     */
    class RecordingFlow(
        private val started: Outcome<SignInStart> = Outcome.Failure(SessionError.Unauthorized),
    ) : SignInFlow {
        val finishedWith = mutableListOf<String>()

        override suspend fun start(
            server: ServerAddress,
            redirectUri: String,
            access: SignInAccess,
        ): Outcome<SignInStart> = started

        override suspend fun finish(
            state: SignInState,
            callbackUri: String,
        ): Outcome<SignedIn> {
            finishedWith += callbackUri
            return Outcome.Success(signedIn)
        }
    }

    /** An adapter for [protocol] that signs in through [signIn]. */
    class FakeAdapter(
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

    /** A pending sign-in held in memory. */
    class MemoryPendingStore(
        var current: PendingSignIn? = null,
    ) : PendingSignInStore {
        override suspend fun save(pending: PendingSignIn) {
            current = pending
        }

        override suspend fun load(): PendingSignIn? = current

        override suspend fun clear() {
            current = null
        }
    }

    /** A coordinator whose pending sign-in is [hasPending] and whose protocol signs in through [flow]. */
    fun coordinator(
        flow: SignInFlow = RecordingFlow(),
        hasPending: Boolean = true,
    ): SignInCoordinator {
        val pending =
            if (hasPending) PendingSignIn(state, Capabilities.NONE, ServerLimits.DEFAULT) else null
        return SignInCoordinator(
            registry = ProtocolRegistry(setOf(FakeAdapter(flow))),
            accounts = FakeAccountRepository(),
            pending = MemoryPendingStore(pending),
            redirectUri = "app://oauth",
        )
    }
}
