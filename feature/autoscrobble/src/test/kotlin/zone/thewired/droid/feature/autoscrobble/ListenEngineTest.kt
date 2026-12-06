package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.nowplaying.PlaySnapshot
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val TELEGRAM = "org.telegram.messenger"

/** What [ListenEngine] does with a play the auto-scrobbler cannot bring about by itself. */
class ListenEngineTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `says a play without a readable title is not posted`() =
        runTest {
            val account = AutoScrobbleTestDoubles.account("1")
            val key = account.key.storageKey
            // A voice-note app is off by default, so the settings switch it on to let it play on the board.
            val settings =
                AutoScrobbleSettings(
                    optIn = AutoScrobbleOptIn.On,
                    playerModes = mapOf(TELEGRAM to PlayerMode.Always),
                    accountPlayers = mapOf(key to setOf(TELEGRAM)),
                )
            var time = Instant.fromEpochMilliseconds(0)
            val clock =
                object : Clock {
                    override fun now(): Instant = time
                }
            val board = PlayerBoard(clock = clock, log = diagnostics.log)
            val queue = AutoScrobbleTestDoubles.RecordingListenQueue()
            val engine =
                ListenEngine(
                    settings = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(settings),
                    accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(account)),
                    output =
                        ListenOutput(
                            delivery = AutoScrobbleTestDoubles.delivery(queue, diagnostics.log),
                            labels = PlayerLabels { "Label:$it" },
                            progress = AutoScrobbleTestDoubles.FakePlayProgressStore(),
                        ),
                    scope = backgroundScope,
                    log = diagnostics.log,
                    board = board,
                    onTick = {},
                )
            // The engine never puts a voice-note app on the board, and such an app's fields are never read.
            board.see(PlaySnapshot(player = TELEGRAM, track = AutoScrobblerHarness.song, isPlaying = true))
            assertTrue(board.arbitrate(settings = settings, signedIn = setOf(key)).isEmpty())
            time += 100.seconds

            engine.handle(AutoScrobbleEvent.Tick)

            assertTrue(queue.added.isEmpty())
            val line = "not posted $TELEGRAM: no readable title"
            assertEquals(1, diagnostics.log.entries.count { it.level == LogLevel.Info && it.message == line })
        }
}
