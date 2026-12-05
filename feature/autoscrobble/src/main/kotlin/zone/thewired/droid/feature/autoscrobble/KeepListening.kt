package zone.thewired.droid.feature.autoscrobble

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink

/** Starts or stops [KeepListeningService] to match the settings. */
public fun interface KeepListening {
    /** Starts the service when auto-scrobble is on and the reader asked to keep listening; else stops it. */
    public fun sync()
}

/** A [KeepListening] that starts and stops the service through the system. */
internal class DefaultKeepListening(
    /** The application context the service is started and stopped from. */
    private val context: Context,
    /** The auto-scrobble settings. */
    private val settings: AutoScrobbleRepository,
    /** The scope the settings are read in. */
    private val scope: CoroutineScope,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** Starts the service an intent names, in the foreground. */
    private val start: (Intent) -> Unit = { ContextCompat.startForegroundService(context, it) },
) : KeepListening {
    override fun sync() {
        scope.launch {
            val current = settings.settings.first()
            val intent = Intent(context, KeepListeningService::class.java)
            if (current.optIn == AutoScrobbleOptIn.On && current.isKeptListening) {
                startService(intent)
            } else {
                context.stopService(intent)
                note(level = LogLevel.Info, message = "keep-listening service stopped")
            }
        }
    }

    /** Starts the service [intent] names; Android 12+ refuses while the app is in the background. */
    private fun startService(intent: Intent) {
        try {
            start(intent)
            note(level = LogLevel.Info, message = "keep-listening service started")
        } catch (e: IllegalStateException) {
            val reason = e::class.simpleName.orEmpty()
            note(level = LogLevel.Warn, message = "keep-listening service not started: $reason")
        }
    }

    /** Writes one step to the log. */
    private fun note(
        level: LogLevel,
        message: String,
    ) {
        log.log(level = level, tag = NOW_PLAYING_TAG, message = message)
    }
}
