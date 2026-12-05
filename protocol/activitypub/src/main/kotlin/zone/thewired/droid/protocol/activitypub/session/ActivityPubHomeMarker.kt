package zone.thewired.droid.protocol.activitypub.session

import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.protocol.activitypub.api.ApiClient
import zone.thewired.droid.protocol.activitypub.api.entity.MarkerEntity
import zone.thewired.droid.protocol.activitypub.api.entity.MarkersEntity

/** The status of a marker write that crossed another client's. */
private const val CONFLICT = 409

/** The status of a server that does not implement an endpoint. */
private const val NOT_IMPLEMENTED = 501

/** The answer where the server keeps no home marker. */
private val NO_HOME_MARKER: Outcome.Failure =
    Outcome.Failure(SessionError.Unsupported(capability = Capability.HomeMarker))

/**
 * The read marker of the home timeline. A server whose markers endpoint turns out to be missing (404 or 501)
 * counts as keeping none for as long as the session lives.
 */
internal class ActivityPubHomeMarker(
    /** The client every call goes through. */
    private val api: ApiClient,
    /** What the server can do; decides whether it is asked at all. */
    private val capabilities: Capabilities,
) {
    /** Whether the markers endpoint turned out to be missing. */
    @Volatile
    private var isMissing = false

    /** The home marker, or null when it was never set. */
    suspend fun read(): Outcome<Marker?> =
        guarded {
            api
                .get<MarkersEntity>(path = MARKERS_PATH, query = mapOf("timeline[]" to "home"))
                .map { it.body.home?.toMarker() }
        }

    /**
     * Moves the home marker to [entryId] and answers with the marker as it now is; a write that crossed another
     * client's is sent once more.
     */
    suspend fun save(entryId: String): Outcome<Marker?> =
        guarded {
            val first = write(entryId)
            if (first.isConflict()) write(entryId) else first
        }

    /** One write of the home marker. */
    private suspend fun write(entryId: String): Outcome<Marker?> {
        val form = mapOf("home[last_read_id]" to listOf(entryId))
        return api.post<MarkersEntity>(path = MARKERS_PATH, form = form).map { it.body.home?.toMarker() }
    }

    /** What [call] gives, unless the server keeps no home marker, whether known before or found out by it. */
    private suspend fun <T> guarded(call: suspend () -> Outcome<T>): Outcome<T> {
        if (isMissing || !capabilities.has(Capability.HomeMarker)) return NO_HOME_MARKER
        val outcome = call()
        if (!outcome.isMissingEndpoint()) return outcome
        isMissing = true
        return NO_HOME_MARKER
    }
}

/** This marker as the app's, or null when it names no entry. */
private fun MarkerEntity.toMarker(): Marker? = lastReadId?.let { Marker(lastReadId = it, version = version) }

/** Whether this is the refusal of a write that crossed another. */
private fun Outcome<*>.isConflict(): Boolean = hasStatus(CONFLICT)

/** Whether this failure says the endpoint is not there. */
private fun Outcome<*>.isMissingEndpoint(): Boolean {
    val isNotFound = this is Outcome.Failure && error == SessionError.NotFound
    return isNotFound || hasStatus(NOT_IMPLEMENTED)
}

/** Whether this is a failure the server answered with [status]. */
private fun Outcome<*>.hasStatus(status: Int): Boolean {
    val error = (this as? Outcome.Failure)?.error
    return error is SessionError.Server && error.status == status
}
