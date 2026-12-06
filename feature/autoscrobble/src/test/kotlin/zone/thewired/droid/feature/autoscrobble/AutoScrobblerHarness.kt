package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.datastore.PlayProgressStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.RawTrack
import kotlin.time.Clock
import kotlin.time.Instant

/** An auto-scrobbler on [test]'s virtual time, with fakes around it. */
@OptIn(ExperimentalCoroutinesApi::class)
internal object AutoScrobblerHarness {
    /** The song the players play unless a test says otherwise. */
    val song = RawTrack("Duvet", "bôa", lengthMillis = 200_000)

    /** One auto-scrobbler and what is around it. */
    class Rig(
        /** The test whose virtual time everything runs on. */
        val test: TestScope,
        settings: AutoScrobbleSettings,
        accounts: List<StoredAccount>,
        log: LogSink,
        /** Where the plays in progress are kept; rigs sharing one stand in for the app before and after a kill. */
        val store: PlayProgressStore = AutoScrobbleTestDoubles.FakePlayProgressStore(),
    ) {
        /** The settings the auto-scrobbler reads. */
        val repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(settings)

        /** Where the listens end up. */
        val queue = AutoScrobbleTestDoubles.RecordingListenQueue()

        /** The auto-scrobbler under test. */
        val scrobbler =
            AutoScrobbler(
                settings = repository,
                accounts = AutoScrobbleTestDoubles.FakeAccountRepository(accounts),
                output =
                    ListenOutput(
                        delivery = AutoScrobbleTestDoubles.delivery(queue, log),
                        labels = PlayerLabels { "Label:$it" },
                        progress = store,
                    ),
                clock =
                    object : Clock {
                        override fun now() = Instant.fromEpochMilliseconds(test.testScheduler.currentTime)
                    },
                scope = test.backgroundScope,
                log = log,
            )

        /** Connects the listener. */
        fun connect() {
            scrobbler.onConnected()
            test.runCurrent()
        }

        /** Reports what [player] does now. */
        fun play(
            player: String,
            track: RawTrack = song,
            isPlaying: Boolean = true,
            isRemote: Boolean = false,
        ) {
            scrobbler.onSnapshot(
                PlaySnapshot(player = player, track = track, isPlaying = isPlaying, isRemote = isRemote),
            )
            test.runCurrent()
        }

        /** Reports that [player] has no session any more. */
        fun gone(player: String) {
            scrobbler.onPlayerGone(player)
            test.runCurrent()
        }

        /** Lets [millis] of virtual time go by. */
        fun pass(millis: Long) {
            test.advanceTimeBy(millis)
            test.runCurrent()
        }
    }
}
