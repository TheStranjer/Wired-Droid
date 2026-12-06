package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.listens.PendingListen
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.nowplaying.PlayerMode
import zone.thewired.droid.core.nowplaying.RawTrack
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private const val SPOTIFY = "com.spotify.music"
private const val YOUTUBE = "com.google.android.youtube"
private const val TELEGRAM = "org.telegram.messenger"
private const val TEN_MINUTES = 600_000L
private const val HALF_SONG = 100_000L

/** What the auto-scrobbler makes of what players report. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobblerTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val first = AutoScrobbleTestDoubles.account("1")
    private val second = AutoScrobbleTestDoubles.account("2")
    private val third = AutoScrobbleTestDoubles.account("3")
    private val a = first.key.storageKey
    private val b = second.key.storageKey
    private val on =
        AutoScrobbleSettings(optIn = AutoScrobbleOptIn.On, accountPlayers = mapOf(a to setOf(SPOTIFY, YOUTUBE)))

    private fun TestScope.rig(
        settings: AutoScrobbleSettings = on,
        accounts: List<StoredAccount> = listOf(first),
        isConnected: Boolean = true,
    ): AutoScrobblerHarness.Rig {
        val rig = AutoScrobblerHarness.Rig(test = this, settings = settings, accounts = accounts, log = diagnostics.log)
        if (isConnected) rig.connect()
        return rig
    }

    /** How many log entries of [level] say [message]. */
    private fun logged(
        message: String,
        level: LogLevel = LogLevel.Info,
    ): Int = diagnostics.log.entries.count { it.level == level && it.message == message }

    @Test
    fun `does nothing until opted in`() =
        runTest {
            val rig = rig(on.copy(optIn = AutoScrobbleOptIn.Undecided))

            rig.play(SPOTIFY)
            rig.play(SPOTIFY)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
            assertTrue(
                rig.repository.settings.value.seenPlayers
                    .isEmpty(),
            )
            assertEquals(1, logged("ignored: not opted in"))
        }

    @Test
    fun `counts nothing once the reader opts out`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY)

            rig.repository.update { it.copy(optIn = AutoScrobbleOptIn.Off) }
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
        }

    @Test
    fun `follows what already plays when opting in`() =
        runTest {
            val rig = rig(on.copy(optIn = AutoScrobbleOptIn.Undecided))
            rig.play(SPOTIFY)

            optIn(rig)
            rig.pass(HALF_SONG)

            assertEquals(1, rig.queue.added.size)
            assertEquals(1, logged("opted in: following 1 players"))
        }

    @Test
    fun `does not follow a player that went away before opting in`() =
        runTest {
            val rig = rig(on.copy(optIn = AutoScrobbleOptIn.Undecided))
            rig.play(SPOTIFY)
            rig.gone(SPOTIFY)

            optIn(rig)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
        }

    @Test
    fun `forgets what played once access is lost`() =
        runTest {
            val rig = rig(on.copy(optIn = AutoScrobbleOptIn.Undecided))
            rig.play(SPOTIFY)
            rig.scrobbler.onAccessLost()
            runCurrent()

            optIn(rig)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
            assertEquals(1, logged("opted in: following 0 players"))
        }

    @Test
    fun `follows a player from the second opt-in on`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY)
            rig.pass(60_000)
            rig.repository.update { it.copy(optIn = AutoScrobbleOptIn.Off) }
            runCurrent()
            rig.pass(30_000)

            optIn(rig)
            rig.pass(HALF_SONG - 1_000)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(1_000)

            assertEquals(1, rig.queue.added.size)
        }

    /** Turns auto-scrobble on in [rig]'s settings, and lets it act on that. */
    private suspend fun optIn(rig: AutoScrobblerHarness.Rig) {
        rig.repository.update { it.copy(optIn = AutoScrobbleOptIn.On) }
        rig.test.runCurrent()
    }

    @Test
    fun `posts a listen from an always app after half the song`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY)

            rig.pass(HALF_SONG - 1_000)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(1_000)

            val counted = Instant.fromEpochMilliseconds(HALF_SONG)
            val expected =
                PendingListen(
                    id = "100000-com.spotify.music",
                    player = SPOTIFY,
                    draft =
                        ScrobbleDraft(
                            title = "Duvet",
                            artist = "bôa",
                            album = "",
                            lengthMillis = 200_000,
                            visibility = Visibility.Public,
                        ),
                    accounts = setOf(a),
                    isConfirmed = true,
                    queuedAt = counted,
                )
            assertEquals(listOf(expected), rig.queue.added)
        }

    @Test
    fun `asks about a guessed artist`() =
        runTest {
            val rig = rig()

            rig.play(YOUTUBE)
            rig.pass(HALF_SONG)
            rig.gone(YOUTUBE)
            rig.play(SPOTIFY, RawTrack("Duvet", lengthMillis = 200_000))
            rig.pass(HALF_SONG)

            assertEquals(listOf(YOUTUBE, SPOTIFY), rig.queue.added.map { it.player })
            assertTrue(rig.queue.added.none { it.isConfirmed })
        }

    @Test
    fun `uses the stored visibility`() =
        runTest {
            val rig = rig(on.copy(visibility = Visibility.Unlisted))

            rig.play(SPOTIFY)
            rig.pass(HALF_SONG)

            val listen = rig.queue.added.single()
            assertEquals(Visibility.Unlisted, listen.draft.visibility)
        }

    @Test
    fun `names the app for the accounts that send its name`() =
        runTest {
            val rig = rig(on.copy(accountNamedPlayers = mapOf(a to setOf(SPOTIFY))))

            rig.play(SPOTIFY)
            rig.pass(HALF_SONG)

            val listen = rig.queue.added.single()
            assertEquals("Label:$SPOTIFY", listen.draft.source)
            assertEquals(setOf(a), listen.namedFor)
        }

    @Test
    fun `goes to every account that allows the app`() =
        runTest {
            val allowed =
                mapOf(
                    a to setOf(SPOTIFY),
                    b to setOf(SPOTIFY),
                    third.key.storageKey to setOf(YOUTUBE),
                    "signed out" to setOf(SPOTIFY),
                )
            val rig = rig(on.copy(accountPlayers = allowed), listOf(first, second, third))

            rig.play(SPOTIFY)
            rig.pass(HALF_SONG)

            assertEquals(
                setOf(a, b),
                rig.queue.added
                    .single()
                    .accounts,
            )
        }

    @Test
    fun `ignores an app set to never, or allowed by no account`() =
        runTest {
            val settings =
                on.copy(
                    playerModes = mapOf(SPOTIFY to PlayerMode.Never),
                    accountPlayers = mapOf(a to setOf(SPOTIFY)),
                )
            val rig = rig(settings)

            rig.play(SPOTIFY)
            rig.play(YOUTUBE)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
        }

    @Test
    fun `drops a play whose app was set to never while it played`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY)

            rig.repository.update { it.copy(playerModes = mapOf(SPOTIFY to PlayerMode.Never)) }
            rig.pass(HALF_SONG)

            assertTrue(rig.queue.added.isEmpty())
            assertEquals(1, logged("not posted $SPOTIFY: the app is set to never"))
        }

    @Test
    fun `says why a play no account takes any more is not posted`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY)

            rig.repository.update { it.copy(accountPlayers = emptyMap()) }
            rig.pass(HALF_SONG)

            assertTrue(rig.queue.added.isEmpty())
            assertEquals(1, logged("not posted $SPOTIFY: no signed-in account takes this app"))
        }

    @Test
    fun `ignores voice notes and does not list them`() =
        runTest {
            val rig = rig(on.copy(accountPlayers = mapOf(a to setOf(TELEGRAM))))

            rig.play(TELEGRAM)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
            assertFalse(TELEGRAM in rig.repository.settings.value.seenPlayers)
        }

    @Test
    fun `lists players it sees`() =
        runTest {
            val rig = rig()

            rig.play(SPOTIFY)

            assertEquals(setOf(SPOTIFY), rig.repository.settings.value.seenPlayers)
        }

    @Test
    fun `lets the higher priority player count`() =
        runTest {
            val rig = rig()

            rig.play(SPOTIFY)
            rig.play(YOUTUBE)
            rig.pass(TEN_MINUTES)

            assertEquals(listOf(SPOTIFY), rig.queue.added.map { it.player })
        }

    @Test
    fun `asks which player when priority is bypassed`() =
        runTest {
            val rig = rig(on.copy(isPriorityBypassed = true))
            rig.play(SPOTIFY)
            rig.play(YOUTUBE)
            assertEquals(listOf(SPOTIFY, YOUTUBE), rig.scrobbler.contested.value)
            rig.pass(TEN_MINUTES)
            assertTrue(rig.queue.added.isEmpty())

            rig.scrobbler.choose(YOUTUBE)
            runCurrent()
            assertTrue(
                rig.scrobbler.contested.value
                    .isEmpty(),
            )
            rig.pass(HALF_SONG)
            assertEquals(listOf(YOUTUBE), rig.queue.added.map { it.player })

            rig.play(YOUTUBE, isPlaying = false)
            assertTrue(
                rig.scrobbler.contested.value
                    .isEmpty(),
            )
            rig.play(YOUTUBE)
            assertEquals(listOf(SPOTIFY, YOUTUBE), rig.scrobbler.contested.value)
        }

    @Test
    fun `counts an unknown length when the player goes away`() =
        runTest {
            val rig = rig()
            rig.play(SPOTIFY, RawTrack("Radio", lengthMillis = null))
            rig.pass(40_000)

            rig.gone(SPOTIFY)
            assertTrue(rig.queue.added.isEmpty())
            rig.pass(300_000)

            val listen = rig.queue.added.single()
            assertEquals("Radio", listen.draft.title)
        }

    @Test
    fun `does not count remote playback`() =
        runTest {
            val rig = rig()

            rig.play(SPOTIFY, isRemote = true)
            rig.pass(TEN_MINUTES)

            assertTrue(rig.queue.added.isEmpty())
        }

    @Test
    fun `knows about access`() =
        runTest {
            val rig = rig(isConnected = false)
            assertNull(rig.scrobbler.hasAccess.value)

            rig.connect()
            assertEquals(true, rig.scrobbler.hasAccess.value)

            rig.play(SPOTIFY)
            rig.scrobbler.onAccessLost()
            runCurrent()
            assertEquals(1, logged(message = "access lost", level = LogLevel.Warn))
            assertEquals(false, rig.scrobbler.hasAccess.value)
            rig.pass(TEN_MINUTES)
            assertTrue(rig.queue.added.isEmpty())

            rig.connect()
            assertEquals(true, rig.scrobbler.hasAccess.value)
        }

    @Test
    fun `flushes when connected`() =
        runTest {
            val rig = rig(isConnected = false)
            val waiting =
                PendingListen(
                    id = "waiting",
                    player = SPOTIFY,
                    draft = ScrobbleDraft("Duvet"),
                    accounts = setOf(a),
                    isConfirmed = true,
                    queuedAt = Instant.fromEpochMilliseconds(0),
                )
            rig.queue.add(waiting)

            rig.connect()

            assertEquals(listOf("waiting" to a), rig.queue.done)
        }
}
