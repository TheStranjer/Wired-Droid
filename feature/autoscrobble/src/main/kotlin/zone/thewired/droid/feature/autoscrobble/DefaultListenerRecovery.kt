package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton

/** How long [DefaultListenerRecovery.recheckSoon] gives the system to bind the listener before it checks. */
private const val RECHECK_GRACE_MILLIS = 5_000L

/** [ListenerRecovery] over the access, the connection and the rebinder. */
@Singleton
internal class DefaultListenerRecovery
    @Inject
    constructor(
        /** Tells whether notification access is on. */
        private val access: ListenerAccess,
        /** Tells whether the listener is bound. */
        private val connection: ListenerConnection,
        /** Asks the system to bind the listener again. */
        private val rebinder: ListenerRebinder,
        /** Runs the watch on the connection and the delayed checks. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ListenerRecovery {
        /** The state found at the last check. */
        private val current = MutableStateFlow<ListenerStatus?>(null)

        override val status = current.asStateFlow()

        /** The delayed check that waits, if any. */
        private var pending: Job? = null

        init {
            scope.launch { connection.hasConnection.collect { val _ = refresh() } }
        }

        override fun recheck(): ListenerStatus {
            val found = refresh()
            if (found == ListenerStatus.Stopped) {
                log.log(
                    level = LogLevel.Warn,
                    tag = NOW_PLAYING_TAG,
                    message = "listener not bound with access on; asking for a rebind",
                )
                rebinder.rebind()
            }
            return found
        }

        override fun recheckSoon() {
            pending?.cancel()
            pending =
                scope.launch {
                    delay(RECHECK_GRACE_MILLIS)
                    val _ = recheck()
                }
        }

        /** Works out the state, stores it, and logs it when it changed. Never rebinds. */
        private fun refresh(): ListenerStatus {
            val next =
                when {
                    !access.isGranted() -> ListenerStatus.NotGranted
                    connection.hasConnection.value -> ListenerStatus.Running
                    else -> ListenerStatus.Stopped
                }
            if (next != current.value) {
                log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = "listener: $next")
            }
            current.value = next
            return next
        }
    }
