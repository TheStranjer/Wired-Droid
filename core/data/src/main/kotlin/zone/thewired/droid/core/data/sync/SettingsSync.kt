package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AppSettings
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.valueOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** The name the app's settings document is stored under on the server. */
private const val APP_NAME = "wired-droid"

/** How many seconds the settings must stay unchanged before they are sent. */
private const val PUSH_DELAY_SECONDS = 3

/**
 * Keeps the settings that follow the account (theme, avatars, media) alike on the device and
 * on the server of the active account, when that server has a settings store (decision 16).
 *
 * The newest change wins. Servers without a settings store, failed requests and unreadable
 * documents are ignored without a trace: the next change tries again.
 */
public class SettingsSync(
    /** The settings on the device. */
    private val settings: AppSettingsRepository,
    /** Tells which account is active. */
    accounts: AccountRepository,
    /** Opens the session of the sync account. */
    private val sessions: SessionProvider,
    /** Stamps local changes. */
    private val clock: Clock,
    /** The scope the sync runs in. */
    private val scope: CoroutineScope,
) {
    /** Whether [start] has been called. */
    private val hasStarted = MutableStateFlow(false)

    /** When the settings last changed, in epoch milliseconds; zero until something changes or is pulled. */
    private val lastChangedAt = MutableStateFlow(0L)

    /** The settings last applied from the server, until the next change of the settings shows them up. */
    private val fromServer = MutableStateFlow<AppSettings?>(null)

    /** The account the settings sync through: the active one when its server has a settings store, else none. */
    private val syncAccount: Flow<AccountKey?> = accounts.activeAccount.map(this::syncKeyOf).distinctUntilChanged()

    /** Whether [start] has been called, so a test can tell the app started the sync. */
    public val isStarted: Boolean
        get() = hasStarted.value

    /** Starts the sync in the scope: it pulls now and whenever the active account changes, and pushes local changes. */
    public fun start() {
        if (!hasStarted.compareAndSet(expect = false, update = true)) return
        scope.launch { syncAccount.collectLatest { key -> if (key != null) pull(key) } }
        scope.launch { pushLocalChanges() }
    }

    /** The key of [account] when its server has a settings store, else null. */
    private fun syncKeyOf(account: StoredAccount?): AccountKey? =
        if (account != null && account.capabilities.has(Capability.SettingsStore)) account.key else null

    /** Applies the server's settings of [key] when they are newer than the local ones. */
    private suspend fun pull(key: AccountKey) {
        val session = sessions.session(key) ?: return
        val text = session.settingsStore.read(APP_NAME).valueOrNull() ?: return
        val remote = parseSyncedSettings(text) ?: return
        if (remote.updatedAt <= lastChangedAt.value) return
        settings.update { current ->
            current.withSynced(remote).also { fromServer.value = it.syncedFieldsOnly() }
        }
        lastChangedAt.value = remote.updatedAt
    }

    /** Sends the settings to the server 3 seconds after the last local change of the synced fields. */
    @OptIn(FlowPreview::class)
    private suspend fun pushLocalChanges() {
        settings.settings
            .map { it.syncedFieldsOnly() }
            .distinctUntilChanged()
            .drop(1)
            .filter { changed -> changed != fromServer.getAndUpdate { null } }
            .debounce(PUSH_DELAY_SECONDS.seconds)
            .collect { changed -> push(changed) }
    }

    /** Stamps [changed] and writes it to the server of the sync account, if there is one. */
    private suspend fun push(changed: AppSettings) {
        val stamp = clock.now().toEpochMilliseconds()
        lastChangedAt.value = stamp
        val key = syncAccount.first() ?: return
        val session = sessions.session(key) ?: return
        // A failed write is not reported: the next change sends the settings again.
        val _ = session.settingsStore.write(app = APP_NAME, json = changed.toSynced(updatedAt = stamp).toJson())
    }
}
