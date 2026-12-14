package zone.thewired.droid.core.data

import androidx.paging.PagingData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.timeline.HandledMarkers
import zone.thewired.droid.core.data.timeline.TimelineCache
import zone.thewired.droid.core.database.SeenPostDao
import zone.thewired.droid.core.database.SeenPostEntity
import zone.thewired.droid.core.database.learning.DeviceImpressionDao
import zone.thewired.droid.core.database.learning.DeviceImpressionEntity
import zone.thewired.droid.core.datastore.DisplayedNotificationStore
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolAdapter
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.signin.SignInAccess
import zone.thewired.droid.core.protocol.signin.SignInFlow
import zone.thewired.droid.core.protocol.signin.SignInStart
import zone.thewired.droid.core.protocol.signin.SignInState
import zone.thewired.droid.core.protocol.signin.SignedIn
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.time.Instant

/** Shared fakes and sample values of this module's tests. */
internal object TestDoubles {
    /** The marker versions dealt with, kept in memory. */
    class MemoryHandledMarkers : HandledMarkers {
        /** The version noted for each account. */
        val versions: MutableMap<AccountKey, Long> = mutableMapOf()

        override suspend fun version(account: AccountKey): Long? = versions[account]

        override suspend fun save(
            account: AccountKey,
            version: Long,
        ) {
            versions[account] = version
        }
    }

    /** An account on `example.social` with the server id [id] and distinctive capabilities and limits. */
    fun account(
        id: String = "1",
        protocol: String = "proto",
    ): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId(protocol), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = "https://example.social/avatars/$id.png",
            capabilities = Capabilities(setOf(Capability.Polls, Capability.Editing)),
            limits =
                ServerLimits(
                    maxCharacters = 1_000,
                    maxMediaAttachments = 6,
                    maxPollOptions = 8,
                    maxPollOptionCharacters = 80,
                    minPollExpirationSeconds = 600,
                    maxPollExpirationSeconds = 604_800,
                ),
        )

    /** A token store that keeps tokens in memory and records what was saved and deleted. */
    class RecordingTokenStore : TokenStore {
        val tokens = mutableMapOf<AccountKey, String>()
        val saved = mutableListOf<AccountKey>()
        val deleted = mutableListOf<AccountKey>()
        val clientCredentials = mutableMapOf<AccountKey, String>()

        override suspend fun save(
            account: AccountKey,
            token: String,
        ) {
            saved += account
            tokens[account] = token
        }

        override suspend fun load(account: AccountKey): String? = tokens[account]

        override suspend fun saveClientCredentials(
            account: AccountKey,
            credentials: String,
        ) {
            clientCredentials[account] = credentials
        }

        override suspend fun loadClientCredentials(account: AccountKey): String? = clientCredentials[account]

        override suspend fun delete(account: AccountKey) {
            deleted += account
            tokens.remove(account)
            clientCredentials.remove(account)
        }
    }

    /** A timeline cache that saves nothing: it pages straight from the server and records what it was told. */
    class RecordingTimelineCache : TimelineCache {
        val calls = mutableListOf<String>()

        override fun pages(
            account: AccountKey,
            timeline: String,
            fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
        ): Flow<PagingData<Post>> = sessionPager(load = fetch).flow

        override suspend fun forget(
            account: AccountKey,
            postKey: String,
        ) {
            calls += "forget ${account.storageKey} $postKey"
        }

        override suspend fun forgetAccount(account: AccountKey) {
            calls += "forgetAccount ${account.storageKey}"
        }
    }

    /** Impressions that are never stored: records which accounts were told to be forgotten. */
    class RecordingDeviceImpressionDao : DeviceImpressionDao {
        /** The accounts whose impressions were deleted, in order. */
        val deleted: MutableList<String> = mutableListOf()

        override suspend fun insertServed(rows: List<DeviceImpressionEntity>) = Unit

        override suspend fun addDwell(
            account: String,
            postId: String,
            millis: Long,
        ): Int = 0

        override suspend fun markEngaged(
            account: String,
            postId: String,
        ): Int = 0

        override suspend fun rowsSince(
            account: String,
            sinceMillis: Long,
        ): List<DeviceImpressionEntity> = emptyList()

        override suspend fun pruneBefore(beforeMillis: Long): Int = 0

        override suspend fun deleteAccount(account: String): Int {
            deleted += account
            return 0
        }
    }

    /** Seen posts that are never stored: records which accounts were told to be forgotten. */
    class RecordingSeenPostDao : SeenPostDao {
        /** The accounts whose seen posts were deleted, in order. */
        val deleted: MutableList<String> = mutableListOf()

        override suspend fun addDwell(
            account: String,
            postId: String,
            dwellMillis: Long,
        ): Int = 0

        override suspend fun insert(row: SeenPostEntity) = Unit

        override suspend fun seenSince(
            account: String,
            sinceMillis: Long,
        ): List<SeenPostEntity> = emptyList()

        override suspend fun pruneBefore(beforeMillis: Long): Int = 0

        override suspend fun deleteAccount(account: String): Int {
            deleted += account
            return 0
        }
    }

    /** The displayed notifications held in memory; counts the writes. */
    class MemoryDisplayedStore : DisplayedNotificationStore {
        private val entries = mutableMapOf<String, Map<String, Instant>>()

        /** How many times something was added or removed. */
        var writes = 0

        override suspend fun displayed(account: String): Map<String, Instant> = entries[account].orEmpty()

        override suspend fun add(
            account: String,
            ids: Collection<String>,
            at: Instant,
        ) {
            writes += 1
            entries[account] = entries[account].orEmpty() + ids.associateWith { at }
        }

        override suspend fun remove(
            account: String,
            ids: Collection<String>,
        ) {
            writes += 1
            entries[account] = entries[account].orEmpty() - ids.toSet()
        }
    }

    /** An account list held in memory; the active account is always the first. */
    class MemoryAccountRepository : AccountRepository {
        private val list = MutableStateFlow<List<StoredAccount>>(emptyList())

        override val accounts: Flow<List<StoredAccount>> = list

        override val activeAccount: Flow<StoredAccount?> = list.map { it.firstOrNull() }

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            list.value = list.value + account
        }

        override suspend fun remove(key: AccountKey) {
            list.value = list.value.filterNot { it.key == key }
        }

        override suspend fun setActive(key: AccountKey) = Unit

        /** Puts [account] in the place of the stored account with the same key. */
        fun replace(account: StoredAccount) {
            list.value = list.value.map { if (it.key == account.key) account else it }
        }
    }

    /** An adapter for the protocol [name] that opens fake sessions and counts them. */
    class FakeAdapter(
        name: String = "proto",
    ) : ProtocolAdapter {
        var opened = 0
        var lastCapabilities: Capabilities? = null
        var lastToken: String? = null
        var detected: Detection? = null
        var detections = 0

        /** Every revoke so far: the server, the token and the client credentials. */
        val revoked = mutableListOf<Triple<ServerAddress, String, String?>>()
        var revokeAnswer: Outcome<Unit> = Outcome.Success(Unit)

        /** When set, a revoke answers only once this completes. */
        var revokeGate: CompletableDeferred<Unit>? = null
        var onRevoke: () -> Unit = {}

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

                override suspend fun revoke(
                    server: ServerAddress,
                    token: String,
                    clientCredentials: String?,
                ): Outcome<Unit> {
                    revoked += Triple(server, token, clientCredentials)
                    onRevoke()
                    revokeGate?.await()
                    return revokeAnswer
                }
            }

        override suspend fun detect(server: ServerAddress): Detection {
            detections += 1
            return detected ?: Detection.Unsupported(id, UnsupportedReason.Unreachable(server.host))
        }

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
}
