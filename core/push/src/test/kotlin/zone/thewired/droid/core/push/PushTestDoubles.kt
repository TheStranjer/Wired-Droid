package zone.thewired.droid.core.push

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.DisplayedNotificationStore
import zone.thewired.droid.core.datastore.PushMarkStore
import zone.thewired.droid.core.datastore.PushRegistrationStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.time.Clock
import kotlin.time.Instant

/** Fakes and samples of the push tests. */
internal object PushTestDoubles {
    /** A gateway whose distributors a test sets and whose calls it reads back. */
    class FakeGateway : UnifiedPushGateway {
        var saved: String? = null
        var default: String? = null
        var installed: List<String> = emptyList()

        /** Every call that changes something: `use <pkg>`, `register <instance>`, `unregister <instance>`. */
        val calls: MutableList<String> = mutableListOf()

        override fun savedDistributor(): String? = saved

        override fun defaultDistributor(): String? = default

        override fun installedDistributors(): List<String> = installed

        override fun useDistributor(packageName: String) {
            calls += "use $packageName"
        }

        override fun register(instance: String) {
            calls += "register $instance"
        }

        override fun unregister(instance: String) {
            calls += "unregister $instance"
        }
    }

    /** The settings held in memory. */
    class MemorySettings(
        initial: AppSettings = AppSettings(),
    ) : AppSettingsRepository {
        val state = MutableStateFlow(initial)

        override val settings: Flow<AppSettings> = state

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            state.value = transform(state.value)
        }
    }

    /** The push marks held in memory. */
    class MemoryMarks : PushMarkStore {
        val marks: MutableMap<String, String> = mutableMapOf()

        override suspend fun lastShown(account: String): String? = marks[account]

        override suspend fun setLastShown(
            account: String,
            notificationId: String,
        ) {
            marks[account] = notificationId
        }

        override suspend fun forget(account: String) {
            marks -= account
        }
    }

    /** The displayed notifications held in memory. */
    class MemoryDisplayed : DisplayedNotificationStore {
        private val entries = mutableMapOf<String, Map<String, Instant>>()

        override suspend fun displayed(account: String): Map<String, Instant> = entries[account].orEmpty()

        override suspend fun add(
            account: String,
            ids: Collection<String>,
            at: Instant,
        ) {
            entries[account] = entries[account].orEmpty() + ids.associateWith { at }
        }

        override suspend fun remove(
            account: String,
            ids: Collection<String>,
        ) {
            entries[account] = entries[account].orEmpty() - ids.toSet()
        }
    }

    /** A clock that always reads the epoch. */
    val fixedClock: Clock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(0)
        }

    /** The registered accounts held in memory. */
    class MemoryRegistrations : PushRegistrationStore {
        var keys: Set<String> = emptySet()

        /** How many times the set was saved. */
        var saves: Int = 0

        override suspend fun registered(): Set<String> = keys

        override suspend fun setRegistered(accounts: Set<String>) {
            keys = accounts
            saves++
        }
    }

    /** A [KeepAwake] that counts its calls. */
    class CountingKeepAwake : KeepAwake {
        var acquired: Int = 0
        var released: Int = 0

        override fun acquire() {
            acquired++
        }

        override fun release() {
            released++
        }
    }

    /** A mention with the server id [id]. */
    fun notification(id: String): Notification =
        Notification(
            id = id,
            type = NotificationType.Mention,
            createdAt = Instant.fromEpochSeconds(0),
            account = SampleData.author(),
            post = SampleData.post(),
            reaction = null,
        )

    /** A successful fetch of notifications with [ids], newest first. */
    fun page(vararg ids: String): Outcome<Page<Notification>> =
        Outcome.Success(Page(items = ids.map(::notification), next = null, previous = null))

    /** An account list held in memory; the active account is always the first. */
    class MemoryAccounts : AccountRepository {
        val list = MutableStateFlow<List<StoredAccount>>(emptyList())

        override val accounts: Flow<List<StoredAccount>> = list

        override val activeAccount: Flow<StoredAccount?> = list.map { it.firstOrNull() }

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) = Unit

        override suspend fun remove(key: AccountKey) = Unit

        override suspend fun setActive(key: AccountKey) = Unit
    }

    /** An account on `example.social` with the server id [id]. */
    fun account(id: String): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = null,
            capabilities = Capabilities.NONE,
            limits = ServerLimits.DEFAULT,
        )

    /** A [PushRegistrar] over fakes that a test drives; the registrar runs in the test's background scope. */
    class Harness(
        test: TestScope,
        log: LogSink,
        initial: AppSettings = AppSettings(),
    ) {
        val gateway = FakeGateway()
        val settings = MemorySettings(initial)
        val accounts = MemoryAccounts()
        val registrations = MemoryRegistrations()
        val sessions = mutableMapOf<AccountKey, FakeAccountSession>()

        val registrar =
            PushRegistrar(
                gateway = gateway,
                accounts = accounts,
                sessions = SessionProvider { key -> sessions[key] },
                settings = settings,
                store = registrations,
                scope = test.backgroundScope,
                log = log,
            )

        /** Signs in the account [id] with a fake session, and returns it. */
        fun addAccount(id: String): StoredAccount {
            val stored = account(id)
            sessions[stored.key] = FakeAccountSession(stored.key, stored.capabilities)
            accounts.list.value = accounts.list.value + stored
            return stored
        }
    }
}
