package zone.thewired.droid.core.update

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import zone.thewired.droid.core.logging.LogSink

/**
 * The process-wide hand-off from [InstallResultReceiver], which Android makes
 * on its own, to whoever waits for an install to end.
 */
public object InstallResults {
    /** What [outcomes] shows, to add to it. */
    private val outcomesState = MutableSharedFlow<InstallOutcome>(extraBufferCapacity = 1)

    /** How each install went, as it is heard; nothing is replayed. */
    public val outcomes: SharedFlow<InstallOutcome> = outcomesState.asSharedFlow()

    /** Where the receiver writes its breadcrumbs, which it cannot be given when Android makes it. */
    @Volatile
    internal var log: LogSink = LogSink { _, _, _ -> }

    /** Tells the collectors of [outcomes] about [outcome]. */
    internal fun post(outcome: InstallOutcome) {
        outcomesState.tryEmit(outcome)
    }
}

/** How an install ended. */
public sealed interface InstallOutcome {
    /** The new version is installed. */
    public data object Installed : InstallOutcome

    /** The install did not happen; [message] is what the system said, if anything. */
    public data class Failed(
        val message: String?,
    ) : InstallOutcome
}
