package zone.thewired.droid.feature.timeline.impressions

import zone.thewired.droid.core.protocol.session.Impression
import kotlin.time.Clock
import kotlin.time.Instant

/** The least dwell the server is told about. */
internal const val MIN_DWELL_MILLIS: Long = 500

/** The most dwell one impression may carry. */
internal const val MAX_DWELL_MILLIS: Long = 3_600_000

/**
 * Measures how long each post stays at least half on screen while the app is in front, and what the reader opened,
 * reading the time from [clock]. Not thread-safe: call it from the main thread only.
 */
internal class ImpressionTracker(
    /** Says what time it is. */
    private val clock: Clock,
) {
    /** Dwell finished so far, by post id, in milliseconds. */
    private val dwell = mutableMapOf<String, Long>()

    /** When each post now at least half on screen started counting; empty while the app is in the background. */
    private val since = mutableMapOf<String, Instant>()

    /** The posts at least half on screen at the last layout, counting or not. */
    private var visible: Set<String> = emptySet()

    /** What the reader opened, by post id. */
    private val opened = mutableMapOf<String, Set<OpenedPart>>()

    /** Whether the app is in front. */
    private var isForeground = true

    /** The list was laid out with [items] between [viewportStart] and [viewportEnd]. */
    fun onLayout(
        items: List<VisibleItem>,
        viewportStart: Int,
        viewportEnd: Int,
    ) {
        val now = clock.now()
        val next =
            items
                .asSequence()
                .filter { it.isHalfVisible(viewportStart = viewportStart, viewportEnd = viewportEnd) }
                .map { it.postId }
                .toSet()
        close(ids = since.keys - next, now = now)
        if (isForeground) start(ids = next, now = now)
        visible = next
    }

    /** The app came to the front ([isInFront] true) or went to the background. */
    fun onForeground(isInFront: Boolean) {
        if (isInFront == isForeground) return
        isForeground = isInFront
        val now = clock.now()
        if (isInFront) start(ids = visible, now = now) else close(ids = since.keys.toSet(), now = now)
    }

    /** The reader opened [part] of the post [postId]. */
    fun markOpened(
        postId: String,
        part: OpenedPart,
    ) {
        opened[postId] = opened[postId].orEmpty() + part
    }

    /** Every impression with at least [minDwellMillis] of dwell, which are forgotten; shorter ones keep counting. */
    fun drain(minDwellMillis: Long = MIN_DWELL_MILLIS): List<Impression> {
        val now = clock.now()
        val open = since.keys.toSet()
        close(ids = open, now = now)
        start(ids = open, now = now)
        val ready = dwell.filterValues { it >= minDwellMillis }.toSortedMap()
        val impressions = ready.map { (postId, millis) -> impression(postId = postId, millis = millis) }
        dwell.keys.removeAll(ready.keys)
        opened.keys.removeAll(ready.keys)
        return impressions
    }

    /** Forgets everything measured and opened so far; the posts on screen count anew from now. */
    fun forget() {
        val _ = drain(minDwellMillis = 0)
        opened.clear()
    }

    /** Starts counting at [now] for each of [ids] that is not counting yet. */
    private fun start(
        ids: Set<String>,
        now: Instant,
    ) {
        ids.forEach { id -> if (id !in since) since[id] = now }
    }

    /** Stops counting each of [ids] at [now] and adds what it counted to its dwell. */
    private fun close(
        ids: Set<String>,
        now: Instant,
    ) {
        ids.forEach { id ->
            since.remove(id)?.let { started -> dwell[id] = (dwell[id] ?: 0L) + (now - started).inWholeMilliseconds }
        }
    }

    /** The impression of the post [postId], seen for [millis] milliseconds. */
    private fun impression(
        postId: String,
        millis: Long,
    ): Impression {
        val parts = opened[postId].orEmpty()
        return Impression(
            postId = postId,
            dwellMillis = minOf(a = millis, b = MAX_DWELL_MILLIS),
            isThreadOpened = OpenedPart.Thread in parts,
            isMediaOpened = OpenedPart.Media in parts,
            isProfileOpened = OpenedPart.Profile in parts,
            isLinkOpened = OpenedPart.Link in parts,
        )
    }
}
