package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton

/** Logs where auto-scrobble stands, at start and on every change. */
@Singleton
public class AutoScrobbleStatusLog
    @Inject
    constructor(
        /** The auto-scrobble settings. */
        private val settings: AutoScrobbleRepository,
        /** Tells which accounts are signed in. */
        private val accounts: AccountRepository,
        /** Tells where the media listener stands. */
        private val recovery: ListenerRecovery,
        /** The scope the watch runs in. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the status lines. */
        private val log: LogSink,
    ) {
        /** Starts writing the status line. */
        public fun start() {
            scope.launch {
                combine(settings.settings, accounts.accounts, recovery.status) { current, signedIn, status ->
                    val keys = signedIn.map { it.key.storageKey }.toSet()
                    statusLine(settings = current, signedIn = keys, status = status)
                }.distinctUntilChanged()
                    .collect { log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = it) }
            }
        }

        /** The line for [settings], the [signedIn] accounts (storage keys) and the listener's [status]. */
        internal fun statusLine(
            settings: AutoScrobbleSettings,
            signedIn: Set<String>,
            status: ListenerStatus?,
        ): String {
            val taking = signedIn.count { it in settings.accountPlayers }
            return "auto-scrobble: ${settings.optIn}, listener ${status ?: "unchecked"}, " +
                "$taking/${signedIn.size} accounts taking listens, ${settings.seenPlayers.size} apps seen"
        }
    }
