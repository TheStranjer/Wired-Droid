package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.CompletedPlay
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayerCatalogue
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.isIgnored

/** How long something may play before its progress is saved again, so that a kill loses no more than this. */
private const val SAVE_EVERY_MILLIS = 30_000L

/**
 * Acts on the auto-scrobbler's events. [handle] must be called for one event at a time, which is what keeps the
 * state here and in [board] safe without locks. Writes breadcrumbs to [log].
 */
internal class ListenEngine(
    /** The auto-scrobble settings. */
    private val settings: AutoScrobbleRepository,
    /** Tells which accounts are signed in. */
    private val accounts: AccountRepository,
    /** Where the counted listens and the plays in progress go. */
    private val output: ListenOutput,
    /** Where posting and the timer run. */
    private val scope: CoroutineScope,
    /** Where the breadcrumbs go. */
    private val log: LogSink,
    /** What the players do. */
    private val board: PlayerBoard,
    /** Asks for an [AutoScrobbleEvent.Tick] to be handled. */
    private val onTick: () -> Unit,
) {
    /** Backs [hasAccess]. */
    private val access = MutableStateFlow<Boolean?>(null)

    /** Whether notification access works: null until the listener first connects. */
    val hasAccess: StateFlow<Boolean?> = access.asStateFlow()

    /** The wait for the next play to count. */
    private var timer: Job? = null

    /**
     * The last snapshot of every player that has a session, kept even before the reader opts in, so that opting in
     * can follow them at once.
     */
    private val latest = mutableMapOf<String, PlaySnapshot>()

    /** Saves the plays in progress, and restores them. */
    private val saver = output.saver(board = board, log = log)

    /** Whether the saved plays were already restored, which happens once in the app's process. */
    private var isRestored = false

    /** Whether it was already logged that events are ignored for want of an opt-in. */
    private var isIgnoreLogged = false

    /** Acts on [event]. */
    suspend fun handle(event: AutoScrobbleEvent) {
        when (event) {
            is AutoScrobbleEvent.Connected -> {
                // The breadcrumb comes first, so whoever sees the access also finds it.
                note("connected")
                access.value = true
                if (!isRestored) restore()
                // Posts what was queued while offline.
                scope.launch { output.delivery.flush() }
            }

            is AutoScrobbleEvent.AccessLost -> {
                note(message = "access lost", level = LogLevel.Warn)
                access.value = false
                latest.clear()
                clearAll()
            }

            is AutoScrobbleEvent.Playback -> {
                handlePlayback(event)
            }
        }
    }

    /** Puts the plays saved by an earlier process back on the board. */
    private suspend fun restore() {
        isRestored = true
        // The players report right after connecting. A tick ahead of those reports ends what expired while the app
        // was dead, before they can revive it, and sets the timer.
        if (saver.restore()) handlePlayback(AutoScrobbleEvent.Tick)
    }

    /** Acts on [event] when the reader opted in; else forgets what was tracked, but not what the players report. */
    private suspend fun handlePlayback(event: AutoScrobbleEvent.Playback) {
        if (event is AutoScrobbleEvent.Seen) latest[event.snapshot.player] = event.snapshot
        if (event is AutoScrobbleEvent.Gone) latest.remove(event.player)
        val current = settings.settings.first()
        if (current.optIn == AutoScrobbleOptIn.On) {
            isIgnoreLogged = false
            follow(event = event, current = current)
        } else {
            clearAll()
            if (!isIgnoreLogged) note("ignored: not opted in")
            isIgnoreLogged = true
        }
    }

    /** Applies [event] to the players, by the [current] settings. */
    private suspend fun follow(
        event: AutoScrobbleEvent.Playback,
        current: AutoScrobbleSettings,
    ) {
        when (event) {
            is AutoScrobbleEvent.Seen -> {
                see(snapshot = event.snapshot, current = current)
            }

            is AutoScrobbleEvent.Gone -> {
                board.leave(event.player)
                rearbitrate(current)
            }

            is AutoScrobbleEvent.Chosen -> {
                board.choose(event.player)
                rearbitrate(current)
            }

            is AutoScrobbleEvent.Tick -> {
                board.check().forEach { counted(play = it, current = current) }
                scheduleTick()
            }

            is AutoScrobbleEvent.OptedIn -> {
                // Nothing tracked before an opt-out carries over, even if no event came while opted out.
                clearAll()
                val snapshots = latest.values.toList()
                snapshots.forEach { see(snapshot = it, current = current) }
                note("opted in: following ${snapshots.size} players")
            }
        }
        saver.save()
    }

    /** Takes in [snapshot], and lists its player for the settings; voice-note apps are never recorded. */
    private suspend fun see(
        snapshot: PlaySnapshot,
        current: AutoScrobbleSettings,
    ) {
        val player = snapshot.player
        if (PlayerCatalogue.profile(player).isIgnored) return
        if (player !in current.seenPlayers) {
            settings.update { it.copy(seenPlayers = it.seenPlayers + player) }
        }
        board.see(snapshot)
        rearbitrate(current)
    }

    /** Picks again which player counts, then waits for the next play to be due. */
    private suspend fun rearbitrate(current: AutoScrobbleSettings) {
        board.arbitrate(settings = current, signedIn = signedIn()).forEach { counted(play = it, current = current) }
        scheduleTick()
    }

    /** Hands [play] to the delivery, when its app is still allowed by an account; else logs why not. */
    private suspend fun counted(
        play: CompletedPlay,
        current: AutoScrobbleSettings,
    ) {
        val targets = current.accountsFor(player = play.player, signedIn = signedIn())
        val label = output.labels.label(play.player)
        val listen = play.toListen(settings = current, accounts = targets, label = label)
        when {
            targets.isEmpty() -> {
                note("not posted ${play.player}: no signed-in account takes this app")
            }

            current.modeOf(play.player) == PlayerMode.Never -> {
                note("not posted ${play.player}: the app is set to never")
            }

            listen == null -> {
                note("not posted ${play.player}: no readable title")
            }

            else -> {
                note(
                    "counted ${play.player} after ${play.playedMillis} ms: " +
                        "confirmed=${listen.isConfirmed}, ${targets.size} accounts",
                )
                // Posting goes over the network, so it must not hold up the events.
                scope.launch { output.delivery.submit(listen) }
            }
        }
    }

    /** The storage keys of the signed-in accounts. */
    private suspend fun signedIn(): Set<String> =
        accounts.accounts
            .first()
            .map { it.key.storageKey }
            .toSet()

    /** Replaces the timer with one for when the board next has something to do or to save, if it will. */
    private fun scheduleTick() {
        timer?.cancel()
        val waits = listOfNotNull(board.millisUntilDue(), SAVE_EVERY_MILLIS.takeIf { board.isPlaying() })
        timer =
            waits.minOrNull()?.let { wait ->
                scope.launch {
                    delay(wait)
                    onTick()
                }
            }
    }

    /** Stops the timer and forgets every player, the saved plays too. */
    private suspend fun clearAll() {
        timer?.cancel()
        timer = null
        board.clear()
        saver.clear()
    }

    /** Writes [message] as a breadcrumb of [level], which release logs keep unless it is Debug. */
    private fun note(
        message: String,
        level: LogLevel = LogLevel.Info,
    ) {
        log.log(level = level, tag = NOW_PLAYING_TAG, message = message)
    }
}
