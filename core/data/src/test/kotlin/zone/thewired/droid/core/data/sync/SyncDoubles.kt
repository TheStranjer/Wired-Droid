package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.testing.FakeAccountSession
import kotlin.time.Clock
import kotlin.time.Instant

/** Fakes and samples of the settings sync tests. */
internal object SyncDoubles {
    /** The settings held in memory, counting how often they are updated. */
    class MemorySettings : AppSettingsRepository {
        val state = MutableStateFlow(AppSettings())
        var updates = 0

        override val settings: Flow<AppSettings> = state

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            updates += 1
            state.value = transform(state.value)
        }
    }

    /** Everything a [SettingsSync] needs, as fakes that a test drives; time is the test's virtual time. */
    @OptIn(ExperimentalCoroutinesApi::class)
    class Harness(
        test: TestScope,
    ) {
        val settings = MemorySettings()
        val active = MutableStateFlow<StoredAccount?>(null)
        val requested = mutableListOf<AccountKey>()
        val sessions = mutableMapOf<AccountKey, FakeAccountSession>()
        val documents = mutableMapOf<AccountKey, Outcome<String?>>()
        var writeResult: Outcome<Unit> = Outcome.Success(Unit)

        val accounts =
            object : AccountRepository {
                override val accounts: Flow<List<StoredAccount>> = MutableStateFlow(emptyList())
                override val activeAccount: Flow<StoredAccount?> = active

                override suspend fun add(
                    account: StoredAccount,
                    token: String,
                ) = Unit

                override suspend fun remove(key: AccountKey) = Unit

                override suspend fun setActive(key: AccountKey) = Unit
            }

        private val clock =
            object : Clock {
                override fun now(): Instant = Instant.fromEpochMilliseconds(test.currentTime)
            }

        val sync =
            SettingsSync(
                settings = settings,
                accounts = accounts,
                sessions = SessionProvider { key -> sessions[key].also { requested += key } },
                clock = clock,
                scope = test.backgroundScope,
            )

        /** Adds an account whose server has a settings store (or not) and holds [document]; returns it. */
        fun addAccount(
            id: String,
            hasStore: Boolean = true,
            document: Outcome<String?> = Outcome.Success(null),
        ): StoredAccount {
            val features = if (hasStore) setOf(Capability.SettingsStore) else emptySet()
            val stored = account(id).copy(capabilities = Capabilities(features))
            val session = FakeAccountSession(stored.key, stored.capabilities)
            session.settingsStore.read = { documents.getValue(stored.key) }
            session.settingsStore.write = { _, _ -> writeResult }
            sessions[stored.key] = session
            documents[stored.key] = document
            return stored
        }

        /** The calls made on the settings store of [account], oldest first. */
        fun calls(account: StoredAccount): List<String> = sessions.getValue(account.key).settingsStore.calls

        /** The documents written to [account], oldest first. */
        fun writes(account: StoredAccount): List<String> =
            calls(account).filter { it.startsWith("write") }.map { it.substringAfter("write wired-droid ") }
    }

    /** A document of the app's synced settings, as another device would have written it. */
    fun document(
        themeId: String,
        updatedAt: Long,
        areAvatarsShown: Boolean = true,
        isMediaShown: Boolean = true,
    ): Outcome<String?> =
        Outcome.Success(
            SyncedSettings(
                themeId = themeId,
                areAvatarsShown = areAvatarsShown,
                isMediaShown = isMediaShown,
                updatedAt = updatedAt,
            ).toJson(),
        )
}
