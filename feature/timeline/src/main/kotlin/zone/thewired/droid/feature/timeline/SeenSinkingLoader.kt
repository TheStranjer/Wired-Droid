package zone.thewired.droid.feature.timeline

import zone.thewired.droid.core.data.connected.SeenPost
import zone.thewired.droid.core.data.connected.sinkSeen
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.hasViewerInteracted
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page

/**
 * Sinks what the reader has seen in a Connected timeline the server ranks, for a reader whose server keeps nothing
 * about their reading. The server hands the list out a page at a time, so the phone cannot sort all of it: the posts
 * only glanced at are held back and added after the last page, and those read are dropped. Posts the reader acted
 * on, as the server reports, count as read and are dropped too. Pages are changed only where the reader's [consent]
 * is [ConnectedConsent.Connected].
 */
internal class SeenSinkingLoader(
    /** Fetches the server's page at a cursor, the newest for null. */
    private val fetch: suspend (Cursor?) -> Outcome<Page<Post>>,
    /** How far the reader opts in, or null when that is not known. */
    private val consent: suspend () -> ConnectedConsent?,
    /** The posts seen lately, by post id. */
    private val seenLately: suspend () -> Map<String, SeenPost>,
    /** Notes one step for failure reports. */
    private val debug: (String) -> Unit,
) {
    /** What the refresh under way sinks, or null where it leaves the server's pages as they are. */
    private var sinking: Sinking? = null

    /** The page at [cursor]; a null cursor starts a refresh, which decides what its pages sink. */
    suspend fun load(cursor: Cursor?): Outcome<Page<Post>> {
        // Taken before the request, so a page still on its way adds nothing to a later refresh.
        val earlier = sinking
        val outcome = fetch(cursor)
        if (outcome !is Outcome.Success) return outcome
        val current = if (cursor == null) newSinking().also { sinking = it } else earlier
        return if (current == null) outcome else Outcome.Success(current.sink(outcome.value))
    }

    /** What a new refresh sinks, or null when the reader's choice leaves the pages alone. */
    private suspend fun newSinking(): Sinking? =
        if (consent() == ConnectedConsent.Connected) Sinking(seen = seenLately(), debug = debug) else null

    /** What one refresh sinks, and what its pages have held back so far. */
    private class Sinking(
        /** The posts seen when the refresh started, by post id. */
        private val seen: Map<String, SeenPost>,
        /** Notes one step for failure reports. */
        private val debug: (String) -> Unit,
    ) {
        /** The seen posts of the pages so far, waiting for the last one. */
        private val held: MutableList<Post> = mutableListOf()

        /**
         * The unseen posts of [page], holding the seen ones back; the last page ends with all that was held. Posts
         * the reader acted on are dropped. A page with nothing left still leads to the next one.
         */
        fun sink(page: Page<Post>): Page<Post> {
            val fresh = page.items.filterNot { it.hasViewerInteracted() }
            val kept = sinkSeen(posts = fresh, id = { it.id }, seen = seen)
            val (back, unseen) = kept.partition { it.id in seen }
            held += back
            val actedOn = page.items.size - fresh.size
            val leftOut = fresh.size - kept.size
            debug(
                "connected page: ${unseen.size} unseen, ${back.size} held back, " +
                    "$leftOut read left out, $actedOn acted on left out",
            )
            if (page.next != null) return page.copy(items = unseen)
            debug("held-back posts appended: ${held.size}")
            return page.copy(items = unseen + held)
        }
    }
}
