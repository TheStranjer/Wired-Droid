package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.sync.ApplicationScope
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleRepository
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Turns what the media listener reports into listens: it follows each allowed player with a play tracker, lets
 * one player count at a time, and hands each counted play to the delivery. Events are handled one at a time, in
 * order, on [scope]. Writes breadcrumbs to the log. One for the app, so the listener service and the screens
 * share it.
 */
@Singleton
internal class AutoScrobbler
    @Inject
    constructor(
        /** The auto-scrobble settings. */
        private val settings: AutoScrobbleRepository,
        /** Tells which accounts are signed in. */
        accounts: AccountRepository,
        /** Where the counted listens and the plays in progress go. */
        output: ListenOutput,
        /** Tells the time. */
        clock: Clock,
        /** Where the events are handled. */
        @param:ApplicationScope private val scope: CoroutineScope,
        /** Where the breadcrumbs go. */
        log: LogSink,
    ) : PlaySnapshotSink,
        PlayerContest {
        /** What waits to be handled; the sink is called on the main thread, which must not wait. */
        private val events = Channel<AutoScrobbleEvent>(Channel.UNLIMITED)

        /** What the players do. */
        private val board = PlayerBoard(clock = clock, log = log)

        /** What acts on the events. */
        private val engine =
            ListenEngine(
                settings = settings,
                accounts = accounts,
                output = output,
                scope = scope,
                log = log,
                board = board,
                onTick = { send(AutoScrobbleEvent.Tick) },
            )

        /** The one coroutine that handles [events], once the listener has connected. */
        private var consumer: Job? = null

        /** The one coroutine that reports each opt-in, once the listener has connected. */
        private var optInWatcher: Job? = null

        /** Whether notification access works: null until the listener first connects. */
        val hasAccess: StateFlow<Boolean?> = engine.hasAccess

        /** The players waiting for the reader to pick one, best ranked first; empty when none are. */
        override val contested: StateFlow<List<String>> = board.contested

        /** The reader picked [player] among the contested ones. */
        override fun choose(player: String) {
            send(AutoScrobbleEvent.Chosen(player))
        }

        override fun onConnected() {
            if (consumer == null) {
                consumer = scope.launch { for (event in events) engine.handle(event) }
                optInWatcher =
                    scope.launch {
                        settings.settings
                            .map { it.optIn == AutoScrobbleOptIn.On }
                            .distinctUntilChanged()
                            // Starting out opted in is no opt-in: handling it would forget the restored plays.
                            .dropWhile { isOn -> isOn }
                            .collect { isOn -> if (isOn) send(AutoScrobbleEvent.OptedIn) }
                    }
            }
            send(AutoScrobbleEvent.Connected)
        }

        override fun onSnapshot(snapshot: PlaySnapshot) {
            send(AutoScrobbleEvent.Seen(snapshot))
        }

        override fun onPlayerGone(player: String) {
            send(AutoScrobbleEvent.Gone(player))
        }

        override fun onAccessLost() {
            send(AutoScrobbleEvent.AccessLost)
        }

        /** Queues [event]; the channel has no limit, so this always succeeds. */
        private fun send(event: AutoScrobbleEvent) {
            events.trySend(event)
        }
    }
