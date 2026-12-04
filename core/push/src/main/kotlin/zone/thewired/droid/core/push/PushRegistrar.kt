package zone.thewired.droid.core.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.datastore.PushRegistrationStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "PushRegistrar"

/**
 * Decides which accounts are registered for push (decision 14): while push is on, every account
 * is registered with the distributor under its storage key, new accounts as they appear and
 * removed ones dropped. Turning push off unsubscribes and unregisters every account. The set of
 * registered accounts is kept on disk, so a restart neither forgets an account that is gone nor
 * leaves one registered after push is turned off.
 */
@Singleton
public class PushRegistrar
    @Inject
    constructor(
        /** The UnifiedPush calls. */
        private val gateway: UnifiedPushGateway,
        /** Tells which accounts exist. */
        private val accounts: AccountRepository,
        /** Opens the session of an account, to unsubscribe it. */
        private val sessions: SessionProvider,
        /** Holds the push switch. */
        private val settings: AppSettingsRepository,
        /** Keeps the registered accounts across restarts. */
        private val store: PushRegistrationStore,
        /** The scope the registrar runs in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : PushSwitch {
        /** Whether [start] has been called. */
        private val hasStarted = MutableStateFlow(false)

        /** The writable [status]. */
        private val mutableStatus = MutableStateFlow<PushStatus>(PushStatus.Off)

        /** The storage keys registered so far. */
        private val registered = MutableStateFlow<Set<String>>(emptySet())

        override val status: StateFlow<PushStatus> = mutableStatus.asStateFlow()

        /** Whether [start] has been called, so a test can tell the app started the registrar. */
        public val isStarted: Boolean
            get() = hasStarted.value

        /** Starts watching the push switch and the accounts in the scope; later calls do nothing. */
        public fun start() {
            if (!hasStarted.compareAndSet(expect = false, update = true)) return
            scope.launch {
                registered.value = store.registered()
                debug("loaded ${registered.value.size} registrations")
                settings.settings
                    .map { it.isPushEnabled }
                    .distinctUntilChanged()
                    .collectLatest { isOn ->
                        if (isOn) {
                            mutableStatus.value = PushStatus.On
                            accounts.accounts.collect { list -> registerAll(list) }
                        }
                    }
            }
        }

        override suspend fun enable() {
            val distributor =
                gateway.savedDistributor()
                    ?: gateway.defaultDistributor()
                    ?: gateway.installedDistributors().firstOrNull()
            if (distributor == null) {
                debug("no distributor installed")
                mutableStatus.value = PushStatus.NoDistributor
                return
            }
            gateway.useDistributor(distributor)
            debug("distributor chosen: $distributor")
            settings.update { it.copy(isPushEnabled = true) }
            mutableStatus.value = PushStatus.On
        }

        override suspend fun disable() {
            settings.update { it.copy(isPushEnabled = false) }
            // Before the first pass has loaded the set, it is only on disk.
            val keys = registered.value.ifEmpty { store.registered() }
            for (key in keys) {
                // The outcome is ignored: the server forgets subscriptions that are dead.
                val session = AccountKey.parse(key)?.let { sessions.session(it) }
                if (session != null) {
                    val _ = session.push.unsubscribe()
                }
                gateway.unregister(key)
            }
            registered.value = emptySet()
            store.setRegistered(emptySet())
            mutableStatus.value = PushStatus.Off
            debug("push turned off")
        }

        /** Shows [reason] as the status, for when registering or subscribing failed. */
        public fun markFailed(reason: String) {
            mutableStatus.value = PushStatus.Failed(reason)
            debug("push failed: $reason")
        }

        /** Registers the accounts of [list] that are new and unregisters the ones that are gone. */
        private suspend fun registerAll(list: List<StoredAccount>) {
            val keys = list.map { it.key.storageKey }.toSet()
            val added = keys - registered.value
            val removed = registered.value - keys
            added.forEach(gateway::register)
            removed.forEach(gateway::unregister)
            registered.value = keys
            if (added.isNotEmpty() || removed.isNotEmpty()) store.setRegistered(keys)
            debug("registered ${added.size}, dropped ${removed.size}")
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
