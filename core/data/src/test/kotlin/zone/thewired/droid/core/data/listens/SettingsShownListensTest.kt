package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sync.SyncDoubles.MemorySettings
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Tests which latest listens post lists show, as the reader's settings say. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsShownListensTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = FakeAccountSession(account = key, capabilities = Capabilities(setOf(Capability.Scrobbles)))
    private val settings = MemorySettings()

    /** The test's virtual time as a clock. */
    private fun TestScope.virtualClock(): Clock {
        val scheduler = testScheduler
        return object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(scheduler.currentTime)
        }
    }

    /** A listen that is [age] old now. */
    private fun TestScope.listenAged(age: Duration): Scrobble =
        SampleData.scrobble(id = "s1").copy(createdAt = virtualClock().now() - age)

    /** Makes the server answer [listen]. */
    private fun answer(listen: Scrobble) {
        session.scrobbles.scrobbles = { _, _ ->
            Outcome.Success(Page(items = listOf(listen), next = null, previous = null))
        }
    }

    private fun TestScope.newShown(): SettingsShownListens {
        val clock = virtualClock()
        val latest =
            LatestListens(
                sessions = SessionProvider { session },
                clock = clock,
                scope = backgroundScope,
                log = diagnostics.log,
            )
        return SettingsShownListens(latest = latest, repository = settings, clock = clock, scope = backgroundScope)
    }

    private fun TestScope.ask(shown: ShownListens) {
        shown.request(account = key, authorId = "7")
        runCurrent()
    }

    @Test
    fun `shows a recent listen`() =
        runTest {
            val listen = listenAged(age = 1.hours)
            answer(listen)
            val shown = newShown()
            runCurrent()
            ask(shown)
            assertEquals(mapOf("7" to listen), shown.shown(key).first())
        }

    @Test
    fun `hides listens older than the maximum age`() =
        runTest {
            val listen = listenAged(age = 3.days)
            answer(listen)
            val shown = newShown()
            runCurrent()
            ask(shown)
            assertEquals(emptyMap(), shown.shown(key).first())
            settings.update { it.copy(listenMaxAgeAmount = 4) }
            assertEquals(mapOf("7" to listen), shown.shown(key).first())
        }

    @Test
    fun `hides every listen while listens are hidden`() =
        runTest {
            answer(listenAged(age = 1.hours))
            val shown = newShown()
            runCurrent()
            ask(shown)
            settings.update { it.copy(areListensShown = false) }
            assertEquals(emptyMap(), shown.shown(key).first())
        }

    @Test
    fun `asks nothing while listens are hidden`() =
        runTest {
            answer(listenAged(age = 1.hours))
            settings.update { it.copy(areListensShown = false) }
            val shown = newShown()
            runCurrent()
            ask(shown)
            assertEquals(emptyList(), session.scrobbles.calls)
            settings.update { it.copy(areListensShown = true) }
            runCurrent()
            ask(shown)
            assertEquals(listOf("scrobbles 7 null limit 1"), session.scrobbles.calls)
        }

    @Test
    fun `asks nothing before the settings are read`() =
        runTest {
            answer(listenAged(age = 1.hours))
            val shown = newShown()
            shown.request(account = key, authorId = "7")
            runCurrent()
            assertEquals(emptyList(), session.scrobbles.calls)
        }
}
