package zone.thewired.droid.feature.autoscrobble

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import zone.thewired.droid.core.model.Visibility
import kotlin.test.Test
import kotlin.test.assertEquals

/** The status line of auto-scrobble. */
@OptIn(ExperimentalCoroutinesApi::class)
class AutoScrobbleStatusLogTest {
    private val account = AutoScrobbleTestDoubles.account("1")
    private val repository = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(AutoScrobbleSettings())
    private val recovery = AutoScrobbleTestDoubles.FakeListenerRecovery()
    private val log = AutoScrobbleFixtures.RecordingLog()

    private fun statusLog(scope: CoroutineScope): AutoScrobbleStatusLog =
        AutoScrobbleStatusLog(
            settings = repository,
            accounts = AutoScrobbleTestDoubles.FakeAccountRepository(listOf(account)),
            recovery = recovery,
            scope = scope,
            log = log,
        )

    @Test
    fun `states the opt-in, the listener, the accounts and the apps`() =
        runTest {
            val settings =
                AutoScrobbleSettings(
                    optIn = AutoScrobbleOptIn.On,
                    accountPlayers = mapOf("a" to emptySet(), "signed out" to emptySet()),
                    seenPlayers = setOf("one", "two", "three"),
                )

            val line =
                statusLog(backgroundScope)
                    .statusLine(settings = settings, signedIn = setOf("a", "b"), status = ListenerStatus.Stopped)

            assertEquals("auto-scrobble: On, listener Stopped, 1/2 accounts taking listens, 3 apps seen", line)
        }

    @Test
    fun `logs once per distinct line`() =
        runTest {
            statusLog(backgroundScope).start()
            runCurrent()
            // The visibility is not part of the line.
            repository.update { it.copy(visibility = Visibility.Unlisted) }
            runCurrent()
            assertEquals(ListenerStatus.Running, recovery.recheck())
            runCurrent()

            val start = "Info NowPlaying: auto-scrobble: Undecided, listener "
            val end = ", 0/1 accounts taking listens, 0 apps seen"
            assertEquals(listOf("${start}unchecked$end", "${start}Running$end"), log.lines.toList())
        }
}
