package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.nowplaying.RawTrack
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The player whose session goes away. */
private const val SPOTIFY = "com.spotify.music"

/** How long the song plays before its player goes away. */
private const val BEFORE_GONE = 60_000L

/** What the auto-scrobbler makes of a player whose session goes away for a while. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobblerGoneTest {
    /** Prints the log of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** A rig whose song has played for [BEFORE_GONE] when its player went away. */
    private fun TestScope.goneRig(): AutoScrobblerHarness.Rig {
        val account = AutoScrobbleTestDoubles.account("1")
        val settings =
            AutoScrobbleSettings(
                optIn = AutoScrobbleOptIn.On,
                accountPlayers = mapOf(account.key.storageKey to setOf(SPOTIFY)),
            )
        val rig =
            AutoScrobblerHarness.Rig(
                test = this,
                settings = settings,
                accounts = listOf(account),
                log = diagnostics.log,
            )
        rig.connect()
        rig.play(SPOTIFY)
        rig.pass(BEFORE_GONE)
        rig.gone(SPOTIFY)
        return rig
    }

    @Test
    fun `carries on when the player comes back`() =
        runTest {
            val rig = goneRig()
            rig.pass(30_000)

            rig.play(SPOTIFY)
            rig.pass(39_000)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(1_000)

            assertEquals(1, rig.queue.added.size)
        }

    @Test
    fun `keeps the play until just before the grace ends`() =
        runTest {
            val rig = goneRig()
            rig.pass(299_000)

            rig.play(SPOTIFY)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(40_000)

            assertEquals(1, rig.queue.added.size)
        }

    @Test
    fun `starts from zero once the grace ended`() =
        runTest {
            val rig = goneRig()
            rig.pass(300_000)
            assertTrue(rig.queue.added.isEmpty())

            rig.play(SPOTIFY)
            rig.pass(99_000)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(1_000)

            assertEquals(1, rig.queue.added.size)
        }

    @Test
    fun `drops the unfinished play when the player comes back with another track`() =
        runTest {
            val rig = goneRig()

            rig.play(SPOTIFY, RawTrack("Other", "bôa", lengthMillis = 200_000))
            rig.pass(99_000)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(1_000)

            assertEquals(listOf("Other"), rig.queue.added.map { it.draft.title })
        }
}
