package zone.thewired.droid.core.data.refresh

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton

/** The name this class writes its log lines under. */
private const val LOG_TAG = "RefreshSignals"

/** How many signals wait for slow collectors before the oldest is dropped. */
private const val BUFFER = 16

/**
 * The app-wide stream of reasons to refresh. Producers [emit]; screens collect [signals] while they
 * are alive and decide for themselves whether a signal concerns them. Signals sent while nobody
 * collects are lost: a screen that starts later loads fresh data anyway.
 */
@Singleton
public class RefreshSignals
    @Inject
    constructor(
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /** Where the signals go out. */
        private val flow =
            MutableSharedFlow<RefreshSignal>(
                extraBufferCapacity = BUFFER,
                onBufferOverflow = BufferOverflow.DROP_OLDEST,
            )

        /** Every signal from now on. */
        public val signals: SharedFlow<RefreshSignal> = flow.asSharedFlow()

        /** Sends [signal] to every collector. */
        public fun emit(signal: RefreshSignal) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = "signal: ${signal.describe()}")
            flow.tryEmit(signal)
        }
    }

/** This signal in a few words for the log, without post content. */
internal fun RefreshSignal.describe(): String =
    when (this) {
        is RefreshSignal.Resumed -> "resumed after ${awayFor.inWholeSeconds}s"
        is RefreshSignal.StreamReconnected -> "stream reconnected (${account.server.origin})"
        is RefreshSignal.PostPublished -> "post published (${post.id})"
    }
