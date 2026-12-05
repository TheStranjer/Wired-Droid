package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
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
import zone.thewired.droid.core.nowplaying.SessionArbiter
import zone.thewired.droid.core.nowplaying.isSamePlayAs
import kotlin.time.Clock
import kotlin.time.Instant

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
        noteTooShort(snapshot)
        snapshots[snapshot.player] = snapshot
        if (snapshot.isPlaying && !snapshot.isRemote && snapshot.track != null) {
            // Only the first report of a stretch of playing sets when it began.
            if (snapshot.player !in startedAt) startedAt[snapshot.player] = clock.now()
        } else {
            startedAt.remove(snapshot.player)
        }
    }

    /** Logs, once per track, that the track of [snapshot] is too short to count. Call before storing it. */
    private fun noteTooShort(snapshot: PlaySnapshot) {
        val track = snapshot.track ?: return
        // An unknown length never makes a track too short.
        val length = track.lengthMillis ?: return
        val isSameTrack = snapshots[snapshot.player]?.track?.isSamePlayAs(track) == true
        if (isSameTrack || ListenRule.thresholdMillis(length) != null) return
        log.log(
            level = LogLevel.Info,
            tag = NOW_PLAYING_TAG,
            message = "${snapshot.player}: too short to count ($length ms)",
        )
    }

    /** Forgets [player]; answers the play that counts because it ended, if one does. */
    fun remove(player: String): CompletedPlay? {
        snapshots.remove(player)
        startedAt.remove(player)
        return trackers.remove(player)?.stop()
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
            snapshots.keys
                .filter { settings.modeOf(it) != PlayerMode.Never }
                .filter { settings.accountsFor(player = it, signedIn = signedIn).isNotEmpty() }
                .toSet()
        trackers.keys.retainAll(eligible)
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

    /** The plays that have now played long enough to count. */
    fun check(): List<CompletedPlay> = trackers.values.mapNotNull { it.check() }

    /** How long until the next play counts if nothing changes, or null when none will. */
    fun millisUntilDue(): Long? = trackers.values.mapNotNull { it.millisUntilDue() }.minOrNull()

    /** Forgets every player and the reader's choice. */
    fun clear() {
        snapshots.clear()
        trackers.clear()
        startedAt.clear()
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
