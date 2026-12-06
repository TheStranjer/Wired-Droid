package zone.thewired.droid.core.nowplaying

import kotlin.time.Clock
import kotlin.time.Instant

/** A position under this, reached from at least this much further on, is a restart of a counted play. */
private const val RESTART_MILLIS = 5_000L

/** Whether going from [from] to [to] goes back to the start, as repeat-one or dragging back does. */
private fun isRestart(
    from: Long?,
    to: Long?,
): Boolean = from != null && to != null && to < RESTART_MILLIS && from - to >= RESTART_MILLIS

/** Follows what [player] plays and says when a play counts as a listen, by [ListenRule]. [clock] tells the time. */
public class PlayTracker(
    /** The package name of the player followed. */
    private val player: String,
    /** The time source; tests pass a fake. */
    private val clock: Clock,
) {
    /** The track of the current play, or null before the first one and after [stop]. */
    private var track: RawTrack? = null

    /** The time the current play has spent playing, up to the last closed stretch. */
    private var playedMillis: Long = 0L

    /** When the running stretch of playing began, or null when not playing. */
    private var playingSince: Instant? = null

    /** Whether the current play has already counted. */
    private var isCounted: Boolean = false

    /** The position the player last reported, or null when it did not say. */
    private var lastPosition: Long? = null

    /** Whether a stretch of playing is running now. */
    public val isPlaying: Boolean
        get() = playingSince != null

    /** Takes in what the player reports now; answers the play that counted because of it, if one did. */
    public fun update(snapshot: PlaySnapshot): CompletedPlay? {
        val now = clock.now()
        closeStretch(now)
        // Players send empty metadata between tracks, so it leaves the current play as it is.
        val reported = snapshot.track?.takeUnless { it.title.isBlank() }
        var ended: CompletedPlay? = null
        if (reported != null) {
            if (isNewPlay(next = reported, position = snapshot.positionMillis)) {
                ended = endPlay(now)
                playedMillis = 0L
                isCounted = false
            }
            track = reported
        }
        lastPosition = snapshot.positionMillis
        if (snapshot.isPlaying && !snapshot.isRemote && track != null) playingSince = now
        return ended ?: countIfDue(now)
    }

    /** Adds the time played since the last call, for a timer; answers the play that counted, if one did. */
    public fun check(): CompletedPlay? {
        val now = clock.now()
        val isRunning = playingSince != null
        closeStretch(now)
        if (isRunning) playingSince = now
        return countIfDue(now)
    }

    /**
     * How long, in milliseconds, until the current play counts if it keeps playing; null when it is not
     * playing, has counted, or never will.
     */
    public fun millisUntilDue(): Long? {
        val since = playingSince ?: return null
        val current = track?.takeUnless { isCounted } ?: return null
        val threshold = ListenRule.thresholdMillis(current.lengthMillis) ?: return null
        val playedSoFar = playedMillis + (clock.now() - since).inWholeMilliseconds
        return (threshold - playedSoFar).coerceAtLeast(minimumValue = 0L)
    }

    /** The current play, its time played counted up to now, or null when there is none. Changes nothing. */
    public fun progress(): PlayProgress? {
        val current = track ?: return null
        val running = playingSince?.let { (clock.now() - it).inWholeMilliseconds } ?: 0L
        return PlayProgress(track = current, playedMillis = playedMillis + running, isCounted = isCounted)
    }

    /** Makes [progress] the current play, paused, so that a later [update] with its track carries it on. */
    public fun resume(progress: PlayProgress) {
        track = progress.track
        playedMillis = progress.playedMillis
        isCounted = progress.isCounted
        playingSince = null
        lastPosition = null
    }

    /**
     * Keeps the current play while the player is away: its time played and whether it counted stay, and time
     * does not count until the next [update].
     */
    public fun hold() {
        closeStretch(clock.now())
    }

    /**
     * Ends the play for good: answers the play that counts now that it ended, if it had not counted and either
     * reached its threshold or is an unknown length that ran 30 s or more.
     */
    public fun stop(): CompletedPlay? {
        val now = clock.now()
        closeStretch(now)
        val ended = endPlay(now)
        track = null
        return ended
    }

    /** Adds the running stretch, if any, to the time played and ends it at [now]. */
    private fun closeStretch(now: Instant) {
        val since = playingSince ?: return
        playedMillis += (now - since).inWholeMilliseconds
        playingSince = null
    }

    /** Whether [next], reported at [position], starts a play other than the current one. */
    private fun isNewPlay(
        next: RawTrack,
        position: Long?,
    ): Boolean {
        val current = track ?: return true
        // Only a counted play starts over; one that has not keeps its time.
        val isStartedOver = isCounted && isRestart(from = lastPosition, to = position)
        return !current.isSamePlayAs(next) || isStartedOver
    }

    /**
     * The listen the current play makes by ending at [now], if it had not counted and has reached its threshold
     * or counts at its end.
     */
    private fun endPlay(now: Instant): CompletedPlay? {
        val ending = track ?: return null
        val threshold = ListenRule.thresholdMillis(ending.lengthMillis)
        val hasReachedThreshold = threshold != null && playedMillis >= threshold
        val isDue =
            !isCounted &&
                (
                    hasReachedThreshold ||
                        ListenRule.countsAtEnd(lengthMillis = ending.lengthMillis, playedMillis = playedMillis)
                )
        return if (isDue) {
            CompletedPlay(player = player, track = ending, playedMillis = playedMillis, countedAt = now)
        } else {
            null
        }
    }

    /** The listen the current play makes at [now], if it has just played long enough. Call with no time pending. */
    private fun countIfDue(now: Instant): CompletedPlay? {
        val current = track ?: return null
        val threshold = ListenRule.thresholdMillis(current.lengthMillis) ?: return null
        if (isCounted || playedMillis < threshold) return null
        isCounted = true
        return CompletedPlay(player = player, track = current, playedMillis = playedMillis, countedAt = now)
    }
}
