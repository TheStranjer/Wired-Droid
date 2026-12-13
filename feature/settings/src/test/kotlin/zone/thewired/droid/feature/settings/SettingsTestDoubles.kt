package zone.thewired.droid.feature.settings

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.signout.AccountSignOut
import zone.thewired.droid.core.data.timeline.DefaultTimeline
import zone.thewired.droid.core.data.timeline.DefaultTimelines
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.TokenStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.push.PushStatus
import zone.thewired.droid.core.push.PushSwitch
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.core.update.ApkDownloader
import zone.thewired.droid.core.update.ApkInstaller
import zone.thewired.droid.core.update.LATEST_RELEASE_URL
import zone.thewired.droid.core.update.ReleaseLookup
import zone.thewired.droid.core.update.UpdateCoordinator
import zone.thewired.droid.core.update.UpdateEnvironment
import zone.thewired.droid.core.update.UpdateInstallation
import java.io.File

/** Shared fakes and sample values of this module's tests. */
internal object SettingsTestDoubles {
    /** A device as the diagnostics header describes it. */
    val device = DeviceInfo(appVersion = "0.1.0", androidVersion = "15", device = "Google Pixel 9")

    /** A release build at version 1.0.0 that no store installed, so it updates itself. */
    val environment =
        UpdateEnvironment(
            packageName = "zone.thewired.droid",
            versionCode = 1_000_000,
            versionName = "1.0.0",
            installerPackage = null,
        )

    /** Answers under which release 1.1.0 is out, and its APK is refused with a 404. */
    val releaseRoutes =
        mapOf(
            LATEST_RELEASE_URL to
                """{"tag_name":"v1.1.0","assets":[""" +
                """{"name":"SHA256SUMS","size":1,"browser_download_url":"https://example.invalid/SHA256SUMS"},""" +
                """{"name":"app.apk","size":8,"browser_download_url":"https://example.invalid/app.apk"}]}""",
            "https://example.invalid/SHA256SUMS" to "${"a".repeat(64)}  app.apk",
        )

    /**
     * An updater over [settings] that downloads into [directory] on [downloads] and whose requests answer from
     * [routes]; with none, each is refused with a 404.
     */
    fun updateCoordinator(
        settings: AppSettingsRepository,
        scope: CoroutineScope,
        log: LogSink,
        directory: File,
        routes: Map<String, String> = emptyMap(),
        downloads: CoroutineDispatcher = Dispatchers.IO,
    ): UpdateCoordinator {
        val http = mockHttpClient(routes)
        return UpdateCoordinator(
            settings = settings,
            lookup = ReleaseLookup(http = http, log = log),
            environment = environment,
            clock = SettingsViewModelTest.FixedClock,
            scope = scope,
            log = log,
            installation =
                UpdateInstallation(
                    downloader =
                        ApkDownloader(http = http, directory = directory, log = log, dispatcher = downloads),
                    installer = IgnoringInstaller,
                    results = MutableSharedFlow(),
                ),
        )
    }

    /** An installer that does nothing with the file it is handed. */
    private object IgnoringInstaller : ApkInstaller {
        override fun install(file: File) = Unit
    }

    /** An account on `example.social` with the server id [id] and [features]. */
    fun account(
        id: String,
        features: Set<Capability> = emptySet(),
    ): StoredAccount =
        StoredAccount(
            key = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), id),
            handle = Handle("user$id", "example.social"),
            displayName = "User $id",
            avatarUrl = null,
            capabilities = Capabilities(features),
            limits = ServerLimits.DEFAULT,
        )

    /** A sign-out over [accounts] that has no session, protocol or step, so it only forgets the account. */
    fun signOuts(
        accounts: AccountRepository,
        scope: CoroutineScope,
        log: LogSink,
    ): AccountSignOut =
        AccountSignOut(
            accounts = accounts,
            sessions = SessionProvider { null },
            tokens = FakeTokenStore(),
            registry = ProtocolRegistry(emptySet()),
            steps = emptySet(),
            scope = scope,
            log = log,
        )

    /** A token store held in memory. */
    class FakeTokenStore : TokenStore {
        private val tokens = mutableMapOf<AccountKey, String>()
        private val credentials = mutableMapOf<AccountKey, String>()

        override suspend fun save(
            account: AccountKey,
            token: String,
        ) {
            tokens[account] = token
        }

        override suspend fun load(account: AccountKey): String? = tokens[account]

        override suspend fun saveClientCredentials(
            account: AccountKey,
            credentials: String,
        ) {
            this.credentials[account] = credentials
        }

        override suspend fun loadClientCredentials(account: AccountKey): String? = credentials[account]

        override suspend fun delete(account: AccountKey) {
            tokens -= account
            credentials -= account
        }
    }

    /** An account repository held in memory; only its account list matters to the settings. */
    class FakeAccountRepository(
        initial: List<StoredAccount> = emptyList(),
    ) : AccountRepository {
        override val accounts = MutableStateFlow(initial)
        override val activeAccount = MutableStateFlow(initial.firstOrNull())

        override suspend fun add(
            account: StoredAccount,
            token: String,
        ) {
            accounts.value = accounts.value + account
        }

        override suspend fun remove(key: AccountKey) {
            accounts.value = accounts.value.filterNot { it.key == key }
        }

        override suspend fun setActive(key: AccountKey) {
            activeAccount.value = accounts.value.firstOrNull { it.key == key }
        }
    }

    /** Default timelines kept in memory: every account opens on the last choice, [initial] until one is made. */
    class FakeDefaultTimelines(
        initial: DefaultTimeline = DefaultTimeline.Home,
    ) : DefaultTimelines {
        private val current = MutableStateFlow(initial)

        /** The choices that were kept, each with its account, in order. */
        val kept: MutableList<Pair<AccountKey, DefaultTimeline>> = mutableListOf()

        override fun observe(account: AccountKey): Flow<DefaultTimeline> = current

        override suspend fun sync(account: AccountKey) = Unit

        override suspend fun set(
            account: AccountKey,
            choice: DefaultTimeline,
        ) {
            kept += account to choice
            current.value = choice
        }
    }

    /** A push switch that records what was asked and whose status a test sets. */
    class FakePushSwitch : PushSwitch {
        override val status = MutableStateFlow<PushStatus>(PushStatus.Off)
        val calls = mutableListOf<String>()

        override suspend fun enable() {
            calls += "enable"
            status.value = PushStatus.On
        }

        override suspend fun disable() {
            calls += "disable"
            status.value = PushStatus.Off
        }
    }

    /** An app settings repository held in memory. */
    class FakeSettingsRepository(
        initial: AppSettings = AppSettings(),
    ) : AppSettingsRepository {
        val current = MutableStateFlow(initial)
        override val settings = current

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            current.value = transform(current.value)
        }
    }
}
