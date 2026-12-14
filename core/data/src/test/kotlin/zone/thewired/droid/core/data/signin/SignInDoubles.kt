package zone.thewired.droid.core.data.signin

import zone.thewired.droid.core.datastore.TokenCipher
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn

/** Shared fakes and sample values of the sign-in tests. */
internal object SignInDoubles {
    val server = ServerAddress("example.social")
    val protocol = ProtocolId("proto")
    val capabilities = Capabilities(setOf(Capability.Polls, Capability.Editing))
    val limits =
        ServerLimits(
            maxCharacters = 1_000,
            maxMediaAttachments = 6,
            maxPollOptions = 8,
            maxPollOptionCharacters = 80,
            minPollExpirationSeconds = 600,
            maxPollExpirationSeconds = 604_800,
        )
    val state =
        SignInState(
            protocol = protocol,
            server = server,
            redirectUri = "app://oauth",
            values = mapOf("client_secret" to "s3cret-client", "code_verifier" to "verifier-value"),
        )
    val pending = PendingSignIn(state = state, capabilities = capabilities, limits = limits)

    /** The failure the sample flows use when they are told to fail. */
    val failure = Outcome.Failure(SessionError.Unauthorized)
    val signedIn =
        SignedIn(
            account = AccountKey(protocol, server, "7"),
            author =
                Author(
                    id = "7",
                    handle = Handle("alice", "example.social"),
                    displayName = "Alice",
                    avatarUrl = "https://example.social/a.png",
                    emojis = emptyList(),
                    isBot = false,
                    isLocked = false,
                ),
            token = "access-token",
        )

    /** A supported detection by [protocol] of [server] with the sample capabilities and limits. */
    fun supported(
        protocol: ProtocolId = SignInDoubles.protocol,
        server: ServerAddress = SignInDoubles.server,
    ): Detection =
        Detection.Supported(
            protocol = protocol,
            server = server,
            software = ServerSoftware(name = "software", version = "1.0"),
            capabilities = capabilities,
            limits = limits,
        )

    /** A sign-in flow that answers with the given outcomes and records what it was asked. */
    class ScriptedFlow(
        var started: Outcome<SignInStart> = Outcome.Success(SignInStart("https://example.social/authorize", state)),
        var finished: Outcome<SignedIn> = Outcome.Success(signedIn),
    ) : SignInFlow {
        val startedWith = mutableListOf<Pair<ServerAddress, String>>()
        val finishedWith = mutableListOf<Pair<SignInState, String>>()

        /** What each [start] asked for. */
        val accesses = mutableListOf<SignInAccess>()

        override suspend fun start(
            server: ServerAddress,
            redirectUri: String,
            access: SignInAccess,
        ): Outcome<SignInStart> {
            startedWith += server to redirectUri
            accesses += access
            return started
        }

        override suspend fun finish(
            state: SignInState,
            callbackUri: String,
        ): Outcome<SignedIn> {
            finishedWith += state to callbackUri
            return finished
        }
    }

    /** An adapter that reports [detection] and signs in through [signIn]. */
    class ScriptedAdapter(
        name: String = "proto",
        var detection: Detection = supported(ProtocolId(name)),
        override val signIn: SignInFlow = ScriptedFlow(),
    ) : ProtocolAdapter {
        override val id = ProtocolId(name)

        override suspend fun detect(server: ServerAddress): Detection = detection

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
        var clears = 0

        override suspend fun save(pending: PendingSignIn) {
            current = pending
        }

        override suspend fun load(): PendingSignIn? = current

        override suspend fun clear() {
            clears += 1
            current = null
        }
    }

    /** A cipher that reverses the text, remembers the associated data, and refuses what it did not encrypt. */
    class ReversingCipher : TokenCipher {
        val associated = mutableListOf<String>()

        override fun encrypt(
            plaintext: String,
            associatedData: String,
        ): String {
            associated += associatedData
            return "$associatedData:${plaintext.reversed()}"
        }

        override fun decrypt(
            ciphertext: String,
            associatedData: String,
        ): String? {
            val prefix = "$associatedData:"
            return if (ciphertext.startsWith(prefix)) ciphertext.removePrefix(prefix).reversed() else null
        }
    }
}
