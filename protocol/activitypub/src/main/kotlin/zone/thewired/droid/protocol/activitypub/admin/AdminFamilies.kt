package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.BackendFamily

/** The name the dispatcher writes its log lines under. */
private const val LOG_TAG = "AdminFamilies"

/**
 * Finds the server's family once, through [lookup], builds its admin API with [build] and hands every call to it.
 * A failed lookup is not kept, so the next call tries again.
 */
internal class AdminFamilies(
    /** Finds the server's family. */
    private val lookup: suspend () -> Outcome<BackendFamily>,
    /** Builds the admin API of a family. */
    private val build: (BackendFamily) -> FamilyAdmin,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
) {
    /** Keeps two first calls from looking the family up twice. */
    private val mutex = Mutex()

    /** The family's admin API, once found. */
    private var resolved: FamilyAdmin? = null

    /** What [request] answers on the family's admin API, or why the family could not be found. */
    suspend fun <T> call(request: suspend (FamilyAdmin) -> Outcome<T>): Outcome<T> =
        when (val found = resolve()) {
            is Outcome.Success -> request(found.value)
            is Outcome.Failure -> found
        }

    /** The family's admin API, looked up on the first call. */
    private suspend fun resolve(): Outcome<FamilyAdmin> =
        mutex.withLock { resolved?.let { Outcome.Success(it) } ?: lookUp() }

    /** Looks the family up and keeps its admin API. */
    private suspend fun lookUp(): Outcome<FamilyAdmin> {
        debug("family lookup requested")
        val outcome = lookup()
        debug("family lookup: $outcome")
        return outcome.map { family -> build(family).also { resolved = it } }
    }

    /** Writes one step to the log. */
    private fun debug(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}
