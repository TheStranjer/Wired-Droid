package zone.thewired.droid.core.data.refresh

import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How long the app must stay in the background before coming back counts as a return. */
private val RESUME_AFTER: Duration = 2.minutes

/** The name this class writes its log lines under. */
private const val LOG_TAG = "ResumeWatch"

/**
 * Turns the app going to the background and coming back into [RefreshSignal.Resumed], when it stayed
 * away for at least [RESUME_AFTER]. The app tells it about both moments; it reads the time from [clock].
 */
@Singleton
public class ResumeWatch
    @Inject
    constructor(
        /** Where a return is signalled. */
        private val signals: RefreshSignals,
        /** Tells how long the app was away. */
        private val clock: Clock,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) {
        /**
         * When the app went to the background, or null while it is in front. Both callbacks run on the
         * main thread (lifecycle callbacks), so a plain `var` is enough.
         */
        private var leftAt: Instant? = null

        /** The app went to the background. */
        public fun onBackground() {
            leftAt = clock.now()
            debug("app went to the background")
        }

        /** The app came to the front; signals a return when it was away long enough. */
        public fun onForeground() {
            val left = leftAt ?: return
            leftAt = null
            val away = clock.now() - left
            if (away >= RESUME_AFTER) {
                signals.emit(RefreshSignal.Resumed(awayFor = away))
            } else {
                debug("back after ${away.inWholeSeconds}s, no refresh")
            }
        }

        /** Leaves the breadcrumb [message]. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
