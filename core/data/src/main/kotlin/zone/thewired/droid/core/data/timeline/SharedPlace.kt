package zone.thewired.droid.core.data.timeline

import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import zone.thewired.droid.core.model.TimelineKeyOrder
import zone.thewired.droid.core.model.isNewer

/**
 * What [HomeMarkerSync] knows about one account's marker. It only ever moves forward: the entry waiting to be
 * written is the newest one seen, and is newer than the newest one known to be on the server.
 */
internal class SharedPlace {
    /** The entry waiting to be written, or null when none is. */
    var pending: String? = null
        private set

    /** The newest entry known to be on the server, whether read from it or written to it; null when unknown. */
    private var onServer: String? = null

    /** The wait before the next write, or null when none was ever started. */
    var timer: Job? = null

    /** Held while writing, so two writes of one account never cross each other. */
    val writing: Mutex = Mutex()

    /** Notes that [entryId] was seen; it waits to be written when it is newer than everything noted so far. */
    fun queue(entryId: String) {
        val isAhead = TimelineKeyOrder.isNewer(key = entryId, than = onServer)
        if (isAhead && TimelineKeyOrder.isNewer(key = entryId, than = pending)) pending = entryId
    }

    /** Notes that the server's marker is at [entryId] at least; what is not newer no longer waits. */
    fun confirm(entryId: String) {
        if (TimelineKeyOrder.isNewer(key = entryId, than = onServer)) onServer = entryId
        pending = pending?.takeIf { TimelineKeyOrder.isNewer(key = it, than = onServer) }
    }

    /** Forgets what waits, for a server that turns out to keep no marker. */
    fun drop() {
        pending = null
    }
}
