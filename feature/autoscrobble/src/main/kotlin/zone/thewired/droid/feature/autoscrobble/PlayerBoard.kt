package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.datastore.SavedPlays
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.Arbitration
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.ListenRule
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayTracker
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.PlayerPriority
import zone.thewired.droid.core.nowplaying.PlayingPlayer
import zone.thewired.droid.core.nowplaying.RawTrack
import zone.thewired.droid.core.nowplaying.SessionArbiter
import zone.thewired.droid.core.nowplaying.isSamePlayAs
import kotlin.time.Clock
import kotlin.time.Instant

/** How long a player whose session went away keeps its play. */
private const val GONE_GRACE_MILLIS = 300_000L

/**
 * Logs to [log], once per track, that the track of [snapshot] is too short to count. [previous] is the track its
 * player reported before.
 */
internal fun noteTooShort(
    snapshot: PlaySnapshot,
    previous: RawTrack?,
    log: LogSink,
) {
    val track = snapshot.track ?: return
    // An unknown length never makes a track too short.
    val length = track.lengthMillis ?: return
    val isSameTrack = previous?.isSamePlayAs(track) == true
    if (isSameTrack || ListenRule.thresholdMillis(length) != null) return
    log.log(
        level = LogLevel.Info,
        tag = NOW_PLAYING_TAG,
        message = "${snapshot.player}: too short to count ($length ms)",
    )
}

/** How many milliseconds a player gone [since] then still keeps its play at [now]; never below zero. */
internal fun graceLeft(
    since: Instant,
    now: Instant,
): Long = (GONE_GRACE_MILLIS - (now - since).inWholeMilliseconds).coerceAtLeast(minimumValue = 0L)

/**
 * What every player does now, and how long each allowed one has played, with one player counting at a time. Not
 * thread-safe: only the event loop uses it. Writes breadcrumbs to [log].
 */
internal class PlayerBoard(
    /** Tells the time. */
    private val clock: Clock,
    /** Where the breadcrumbs go. */
    private val log: LogSink,
) {
    /** The last snapshot of each player. */
    private val snapshots = mutableMapOf<String, PlaySnapshot>()

    /** The tracker of each allowed player. */
    private val trackers = mutableMapOf<String, PlayTracker>()

    /** Since when each player playing on this phone has played. */
    private val startedAt = mutableMapOf<String, Instant>()

    /** Since when each player holding its play has had no session. */
    private val goneSince = mutableMapOf<String, Instant>()

    /** The player the reader picked, while it keeps playing. */
    private var chosen: String? = null

    /** The last arbitration, so that only changes are logged. */
    private var decided: Arbitration = Arbitration.Idle

    /** Backs [contested]. */
    private val contestedPlayers = MutableStateFlow<List<String>>(emptyList())

    /** The players waiting for the reader to pick one, best ranked first; empty when none are. */
    val contested: StateFlow<List<String>> = contestedPlayers.asStateFlow()

    /** Takes in what a player reports now; [arbitrate] then acts on it. */
    fun see(snapshot: PlaySnapshot) {
        // Before the snapshot is stored, so that the track it replaces is still known.
        noteTooShort(snapshot = snapshot, previous = snapshots[snapshot.player]?.track, log = log)
        if (goneSince.remove(snapshot.player) != null) {
            log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = "${snapshot.player} back; play kept")
        }
        snapshots[snapshot.player] = snapshot
        if (snapshot.isPlaying && !snapshot.isRemote && snapshot.track != null) {
            // Only the first report of a stretch of playing sets when it began.
            if (snapshot.player !in startedAt) startedAt[snapshot.player] = clock.now()
        } else {
            startedAt.remove(snapshot.player)
        }
    }

    /** [player] has no session any more: keeps its play, if it has one, for it to come back to. */
    fun leave(player: String) {
        snapshots.remove(player)
        startedAt.remove(player)
        val tracker = trackers[player] ?: return
        tracker.hold()
        goneSince[player] = clock.now()
        log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = "$player gone; holding its play for 300 s")
    }

    /** The reader picked [player]; [arbitrate] then acts on it. */
    fun choose(player: String) {
        chosen = player
    }

    /**
     * Picks the player that counts, by [settings] and the [signedIn] accounts (storage keys), and feeds every
     * allowed player's tracker, the others as paused; answers the plays that counted.
     */
    fun arbitrate(
        settings: AutoScrobbleSettings,
        signedIn: Set<String>,
    ): List<CompletedPlay> {
        val eligible =
            (snapshots.keys + goneSince.keys)
                .filter { settings.modeOf(it) != PlayerMode.Never }
                .filter { settings.accountsFor(player = it, signedIn = signedIn).isNotEmpty() }
                .toSet()
        trackers.keys.retainAll(eligible)
        goneSince.keys.retainAll(eligible)
        chosen = chosen?.takeIf { it in startedAt }
        val playing =
            startedAt
                .filterKeys { it in eligible }
                .map { (player, since) -> PlayingPlayer(packageName = player, startedAt = since) }
        val arbiter = SessionArbiter(PlayerPriority(settings.priorityOrder))
        val decision =
            arbiter.decide(playing = playing, isBypassed = settings.isPriorityBypassed, chosen = chosen)
        announce(decision)
        val winner = (decision as? Arbitration.Winner)?.player
        return snapshots
            .filterKeys { it in eligible }
            .mapNotNull { (player, snapshot) ->
                val tracker = trackers.getOrPut(player) { PlayTracker(player, clock) }
                tracker.update(snapshot.copy(isPlaying = snapshot.isPlaying && player == winner))
            }
    }

    /**
     * The plays that have now played long enough to count, and those that count because their player did not
     * come back in time.
     */
    fun check(): List<CompletedPlay> {
        val counted = trackers.values.mapNotNull { it.check() }
        val now = clock.now()
        val expired = goneSince.filterValues { graceLeft(since = it, now = now) == 0L }.keys.toList()
        val ended =
            expired.mapNotNull { player ->
                goneSince.remove(player)
                val message = "$player did not come back; play ended"
                log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = message)
                trackers.remove(player)?.stop()
            }
        return counted + ended
    }

    /**
     * How long until [check] has something to do if nothing changes: a play counting or a held one expiring.
     * Null when neither will happen.
     */
    fun millisUntilDue(): Long? {
        val dues = trackers.values.mapNotNull { it.millisUntilDue() }
        val now = clock.now()
        return (dues + goneSince.values.map { graceLeft(since = it, now = now) }).minOrNull()
    }

    /** The play of every followed player as it is now, to be kept. */
    fun progress(): SavedPlays =
        SavedPlays(
            savedAt = clock.now(),
            plays =
                trackers.entries
                    .mapNotNull { (player, tracker) -> tracker.progress()?.let { player to it } }
                    .toMap(),
        )

    /**
     * Takes back the plays of [saved], each as of a player that went away when they were saved: it keeps its play
     * for what is left of the grace.
     */
    fun restore(saved: SavedPlays) {
        saved.plays.forEach { (player, progress) ->
            trackers[player] = PlayTracker(player, clock).apply { resume(progress) }
            goneSince[player] = saved.savedAt
        }
        val seconds = (clock.now() - saved.savedAt).inWholeSeconds
        val message = "restored ${saved.plays.size} plays saved $seconds s ago"
        log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = message)
    }

    /** Whether any followed player's play is running. */
    fun isPlaying(): Boolean = trackers.values.any { it.isPlaying }

    /** Forgets every player and the reader's choice. */
    fun clear() {
        snapshots.clear()
        trackers.clear()
        startedAt.clear()
        goneSince.clear()
        chosen = null
        decided = Arbitration.Idle
        contestedPlayers.value = emptyList()
    }

    /** Publishes the contest of [decision], and logs it when it differs from the last one. */
    private fun announce(decision: Arbitration) {
        contestedPlayers.value = (decision as? Arbitration.Contested)?.players.orEmpty()
        if (decision == decided) return
        decided = decision
        val message =
            when (decision) {
                is Arbitration.Idle -> "idle"
                is Arbitration.Winner -> "winner ${decision.player}"
                is Arbitration.Contested -> "contested: ${decision.players.joinToString()}"
            }
        log.log(level = LogLevel.Info, tag = NOW_PLAYING_TAG, message = message)
    }
}
