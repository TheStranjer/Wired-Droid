package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.datastore.SavedPlays
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.nowplaying.PlayProgress
import zone.thewired.droid.core.nowplaying.RawTrack
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The player whose play is kept. */
private const val SPOTIFY = "com.spotify.music"

/** How long the song plays before the app is killed. */
private const val BEFORE_KILL = 60_000L

/** What the auto-scrobbler keeps of the plays in progress, and makes of them after the app was killed. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobblerRestoreTest {
    /** Prints the log of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The store that outlives a rig. */
    private val store = AutoScrobbleTestDoubles.FakePlayProgressStore()

    /** An opted-in rig keeping its plays in [store], not yet connected. */
    private fun TestScope.rig(): AutoScrobblerHarness.Rig {
        val account = AutoScrobbleTestDoubles.account("1")
        val settings =
            AutoScrobbleSettings(
                optIn = AutoScrobbleOptIn.On,
                accountPlayers = mapOf(account.key.storageKey to setOf(SPOTIFY)),
            )
        return AutoScrobblerHarness.Rig(
            test = this,
            settings = settings,
            accounts = listOf(account),
            log = diagnostics.log,
            store = store,
        )
    }

    /** Stores a play of [track] by Spotify, [played] ms in, saved 6 minutes before the test's time starts. */
    private fun storeOldPlay(
        track: RawTrack,
        played: Long,
    ) {
        val progress = PlayProgress(track = track, playedMillis = played, isCounted = false)
        val savedAt = Instant.fromEpochMilliseconds(0) - 6.minutes
        store.stored = SavedPlays(savedAt = savedAt, plays = mapOf(SPOTIFY to progress))
    }

    /** How many breadcrumbs of [level] start with [prefix]. */
    private fun logged(
        prefix: String,
        level: LogLevel = LogLevel.Info,
    ): Int = diagnostics.log.entries.count { it.level == level && it.message.startsWith(prefix) }

    @Test
    fun `carries a play on after the app was killed`() =
        runTest {
            val before = rig()
            before.connect()
            before.play(SPOTIFY)
            before.pass(BEFORE_KILL)
            assertEquals(
                BEFORE_KILL,
                store.stored
                    ?.plays
                    ?.get(SPOTIFY)
                    ?.playedMillis,
            )

            val after = rig()
            after.connect()
            after.play(SPOTIFY)
            after.pass(39_000)
            assertTrue(after.queue.added.isEmpty())
            after.pass(1_000)

            assertEquals(1, after.queue.added.size)
        }

    @Test
    fun `saves every 30 s while something plays`() =
        runTest {
            val rig = rig()
            rig.connect()
            rig.play(SPOTIFY)

            rig.pass(29_000)
            assertEquals(
                0L,
                store.stored
                    ?.plays
                    ?.get(SPOTIFY)
                    ?.playedMillis,
            )
            rig.pass(1_000)
            assertEquals(
                30_000L,
                store.stored
                    ?.plays
                    ?.get(SPOTIFY)
                    ?.playedMillis,
            )
            rig.play(SPOTIFY, isPlaying = false)
            val saves = logged(prefix = "saved 1 plays", level = LogLevel.Debug)
            rig.pass(600_000)

            assertEquals(saves, logged(prefix = "saved 1 plays", level = LogLevel.Debug))
        }

    @Test
    fun `counts an unknown length whose grace ended while the app was dead`() =
        runTest {
            storeOldPlay(track = RawTrack("Radio", lengthMillis = null), played = 40_000)

            val rig = rig()
            rig.connect()
            runCurrent()

            assertEquals(listOf("Radio"), rig.queue.added.map { it.draft.title })
            assertEquals(emptyMap(), store.stored?.plays)
        }

    @Test
    fun `drops an unfinished song whose grace ended while the app was dead`() =
        runTest {
            storeOldPlay(track = AutoScrobblerHarness.song, played = BEFORE_KILL)

            val rig = rig()
            rig.connect()
            runCurrent()

            assertTrue(rig.queue.added.isEmpty())
            assertEquals(1, logged("restored 1 plays saved 360 s ago"))
        }

    @Test
    fun `does not revive an expired play when its player reports right after connecting`() =
        runTest {
            storeOldPlay(track = AutoScrobblerHarness.song, played = BEFORE_KILL)
            val rig = rig()

            // As the listener does, both are reported before either is handled.
            rig.scrobbler.onConnected()
            rig.play(SPOTIFY)
            rig.pass(40_000)

            assertTrue(rig.queue.added.isEmpty())
        }

    @Test
    fun `forgets the saved plays once the reader opts out`() =
        runTest {
            val rig = rig()
            rig.connect()
            rig.play(SPOTIFY)

            rig.repository.update { it.copy(optIn = AutoScrobbleOptIn.Off) }
            rig.play(SPOTIFY)

            assertNull(store.stored)
        }

    @Test
    fun `restores only on the first connect`() =
        runTest {
            storeOldPlay(track = AutoScrobblerHarness.song, played = BEFORE_KILL)
            val rig = rig()

            rig.connect()
            rig.connect()

            assertEquals(1, logged("restored"))
        }
}
