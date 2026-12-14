package zone.thewired.droid.core.data.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.AccountServerUpdates
import zone.thewired.droid.core.data.AppBuild
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ProtocolRegistry
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** How long what was detected about a server stays fresh. */
private val MAX_AGE = 24.hours

/** How often the accounts are looked over for a server that is due a check. */
private val CHECK_EVERY = 1.hours

/** The tag of the breadcrumbs the refresh leaves. */
private const val LOG_TAG = "server-refresh"

/**
 * Keeps each account's capabilities and limits current (decision 5): when started, and every hour after, it
 * detects again the server of every account checked 24 hours ago or more, by another app version, or never, and
 * stores what it finds. A server that cannot be reached, or no longer supports the account's protocol, keeps what
 * is stored and is tried again an hour later.
 */
@Singleton
public class ServerRefresh
    @Inject
    constructor(
        /** Detects what a server can do. */
        private val registry: ProtocolRegistry,
        /** Tells which accounts exist and when their servers were checked. */
        private val accounts: AccountRepository,
        /** Stores what a check found. */
        private val updates: AccountServerUpdates,
        /** Tells when a check is due and stamps it. */
        private val clock: Clock,
        /** The running app's build, whose version stamps each check. */
        private val build: AppBuild,
        /** The scope the refresh runs in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Whether [start] has been called. */
        private val hasStarted = MutableStateFlow(false)

        /** Whether [start] has been called, so a test can tell the app started the refresh. */
        public val isStarted: Boolean
            get() = hasStarted.value

        /** Starts checking in the scope: now, then every hour, for as long as the scope lives. */
        public fun start() {
            if (!hasStarted.compareAndSet(expect = false, update = true)) return
            scope.launch {
                while (isActive) {
                    refreshDue()
                    delay(CHECK_EVERY)
                }
            }
        }

        /** Checks the server of every account that is due. */
        private suspend fun refreshDue() {
            val now = clock.now()
            accounts.accounts
                .first()
                .filter { it.isDue(now = now, versionCode = build.versionCode) }
                .forEach { refresh(account = it, now = now) }
        }

        /** Detects the server of [account] again and stores what it found, stamped [now]. */
        private suspend fun refresh(
            account: StoredAccount,
            now: Instant,
        ) {
            val host = account.key.server.host
            val checked = account.serverCheckedAt
            if (checked != null && now - checked < MAX_AGE) {
                val old = account.serverCheckedBy
                debug("check due ($host): checked by version ${old ?: "unknown"}, now ${build.versionCode}")
            }
            debug("check requested ($host)")
            val found =
                registry
                    .detect(account.key.server)
                    .filterIsInstance<Detection.Supported>()
                    .firstOrNull { it.protocol == account.key.protocol }
            if (found == null) {
                debug("check failed ($host): keeping what is stored")
                return
            }
            updates.updateServer(
                key = account.key,
                capabilities = found.capabilities,
                limits = found.limits,
                checkedAt = now,
                checkedBy = build.versionCode,
            )
            debug("check done ($host): ${found.capabilities.features.size} capabilities")
        }

        /** Leaves the breadcrumb [message]. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }

/**
 * Whether this account's server is due a check at [now] by the app [versionCode]: never checked, checked by
 * another app version (which may have mapped the server's features differently), or checked [MAX_AGE] or more ago.
 */
internal fun StoredAccount.isDue(
    now: Instant,
    versionCode: Int,
): Boolean {
    val checked = serverCheckedAt ?: return true
    return serverCheckedBy != versionCode || now - checked >= MAX_AGE
}
