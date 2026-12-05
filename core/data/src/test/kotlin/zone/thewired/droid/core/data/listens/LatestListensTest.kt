package zone.thewired.droid.core.data.listens

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LatestListensTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val key = SampleData.accountKey()
    private val session = session(key)
    private val listen = SampleData.scrobble(id = "s1")

    private fun session(
        account: AccountKey,
        capabilities: Capabilities = Capabilities(setOf(Capability.Scrobbles)),
    ): FakeAccountSession = FakeAccountSession(account = account, capabilities = capabilities)

    private fun TestScope.latestListens(
        sessions: SessionProvider = SessionProvider { if (it == key) session else null },
    ): LatestListens =
        LatestListens(
            sessions = sessions,
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.fromEpochMilliseconds(testScheduler.currentTime)
                },
            scope = backgroundScope,
            log = diagnostics.log,
        )

    private fun page(vararg listens: Scrobble): Outcome<Page<Scrobble>> =
        Outcome.Success(Page(items = listens.toList(), next = null, previous = null))

    private fun TestScope.ask(
        latest: LatestListens,
        authorId: String = "7",
        account: AccountKey = key,
    ) {
        latest.request(account = account, authorId = authorId)
        runCurrent()
    }

    private fun breadcrumbs(): List<String> = diagnostics.log.entries.map { it.message }

    private fun calls(vararg authorIds: String): List<String> = authorIds.map { "scrobbles $it null limit 1" }

    @Test
    fun `starts empty`() =
        runTest {
            val latest = latestListens()
            assertEquals(emptyMap(), latest.latest(key).first())
            assertEquals(emptyList(), session.scrobbles.calls)
        }

    @Test
    fun `fetches one listen for an author`() =
        runTest {
            session.scrobbles.scrobbles = { _, _ -> page(listen) }
            val latest = latestListens()
            ask(latest)
            assertEquals(mapOf("7" to listen), latest.latest(key).first())
            assertEquals(calls("7"), session.scrobbles.calls)
        }

    @Test
    fun `asks once while a request is out`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Page<Scrobble>>>()
            session.scrobbles.scrobbles = { _, _ -> answer.await() }
            val latest = latestListens()
            repeat(3) { latest.request(account = key, authorId = "7") }
            runCurrent()
            assertEquals(calls("7"), session.scrobbles.calls)
            answer.complete(page(listen))
            runCurrent()
            assertEquals(mapOf("7" to listen), latest.latest(key).first())
        }

    @Test
    fun `keeps a found listen fresh for a minute`() =
        runTest {
            session.scrobbles.scrobbles = { _, _ -> page(listen) }
            val latest = latestListens()
            ask(latest)
            advanceTimeBy(59.seconds)
            ask(latest)
            assertEquals(calls("7"), session.scrobbles.calls)
            advanceTimeBy(2.seconds)
            ask(latest)
            assertEquals(calls("7", "7"), session.scrobbles.calls)
        }

    @Test
    fun `keeps an empty answer fresh for ten minutes`() =
        runTest {
            session.scrobbles.scrobbles = { _, _ -> page() }
            val latest = latestListens()
            ask(latest)
            assertEquals(emptyMap(), latest.latest(key).first())
            advanceTimeBy(9.minutes + 59.seconds)
            ask(latest)
            assertEquals(calls("7"), session.scrobbles.calls)
            advanceTimeBy(2.seconds)
            ask(latest)
            assertEquals(calls("7", "7"), session.scrobbles.calls)
        }

    @Test
    fun `drops an author whose listens are gone`() =
        runTest {
            session.scrobbles.scrobbles = { _, _ -> page(listen) }
            val latest = latestListens()
            ask(latest)
            assertEquals(mapOf("7" to listen), latest.latest(key).first())
            session.scrobbles.scrobbles = { _, _ -> page() }
            advanceTimeBy(61.seconds)
            ask(latest)
            assertEquals(emptyMap(), latest.latest(key).first())
        }

    @Test
    fun `backs off one author after a failure`() =
        runTest {
            session.scrobbles.scrobbles = { authorId, _ ->
                if (authorId == "7") Outcome.Failure(SessionError.Network("down")) else page(listen)
            }
            val latest = latestListens()
            ask(latest, authorId = "7")
            ask(latest, authorId = "8")
            assertEquals(mapOf("8" to listen), latest.latest(key).first())
            advanceTimeBy(4.minutes + 59.seconds)
            ask(latest, authorId = "7")
            assertEquals(calls("7", "8"), session.scrobbles.calls)
            advanceTimeBy(2.seconds)
            ask(latest, authorId = "7")
            assertEquals(calls("7", "8", "7"), session.scrobbles.calls)
            assertTrue("listens fetched: 0 found, 0 none, 1 failed" in breadcrumbs())
        }

    @Test
    fun `sums up the requests in one line`() =
        runTest {
            session.scrobbles.scrobbles = { authorId, _ ->
                when (authorId) {
                    "1" -> page(listen)
                    "2" -> page()
                    else -> Outcome.Failure(SessionError.Network("down"))
                }
            }
            val latest = latestListens()
            listOf("1", "2", "3").forEach { latest.request(account = key, authorId = it) }
            runCurrent()
            assertEquals(listOf("listens fetched: 1 found, 1 none, 1 failed"), breadcrumbs())
        }

    @Test
    fun `sums up nothing when nothing came back`() =
        runTest {
            val latest = latestListens { null }
            ask(latest)
            assertEquals(listOf("no session for the account"), breadcrumbs())
        }

    @Test
    fun `stops the account when listens are unsupported`() =
        runTest {
            session.scrobbles.scrobbles = { _, _ ->
                Outcome.Failure(SessionError.Unsupported(Capability.Scrobbles))
            }
            val latest = latestListens()
            ask(latest, authorId = "7")
            ask(latest, authorId = "8")
            assertEquals(calls("7"), session.scrobbles.calls)
            assertTrue(breadcrumbs().any { it.startsWith("listens unsupported") })
        }

    @Test
    fun `drops waiting requests once the account is stopped`() =
        runTest {
            val answer = CompletableDeferred<Outcome<Page<Scrobble>>>()
            session.scrobbles.scrobbles = { _, _ -> answer.await() }
            val latest = latestListens()
            listOf("1", "2", "3", "4", "5", "6").forEach { latest.request(account = key, authorId = it) }
            runCurrent()
            answer.complete(Outcome.Failure(SessionError.Unsupported(Capability.Scrobbles)))
            runCurrent()
            assertEquals(calls("1", "2", "3", "4"), session.scrobbles.calls)
        }

    @Test
    fun `asks nothing of a server without listens`() =
        runTest {
            val bare = session(key, capabilities = Capabilities.NONE)
            var opened = 0
            val latest =
                latestListens {
                    opened += 1
                    bare
                }
            ask(latest, authorId = "7")
            ask(latest, authorId = "8")
            assertEquals(emptyList(), bare.scrobbles.calls)
            assertEquals(1, opened)
        }

    @Test
    fun `backs off without a session`() =
        runTest {
            var opened = 0
            val latest =
                latestListens {
                    opened += 1
                    null
                }
            ask(latest)
            assertTrue("no session for the account" in breadcrumbs())
            advanceTimeBy(4.minutes + 59.seconds)
            ask(latest)
            assertEquals(1, opened)
            advanceTimeBy(2.seconds)
            ask(latest)
            assertEquals(2, opened)
        }

    @Test
    fun `keeps accounts apart`() =
        runTest {
            val otherKey = key.copy(server = ServerAddress(host = "other.example"))
            val other = session(otherKey)
            val otherListen = SampleData.scrobble(id = "s2")
            session.scrobbles.scrobbles = { _, _ -> page(listen) }
            other.scrobbles.scrobbles = { _, _ -> page(otherListen) }
            val latest = latestListens { if (it == key) session else other }
            ask(latest, authorId = "7", account = key)
            ask(latest, authorId = "8", account = otherKey)
            assertEquals(mapOf("7" to listen), latest.latest(key).first())
            assertEquals(mapOf("8" to otherListen), latest.latest(otherKey).first())
        }

    @Test
    fun `runs at most four requests at once`() =
        runTest {
            val authors = listOf("1", "2", "3", "4", "5", "6")
            val answers = authors.associateWith { CompletableDeferred<Outcome<Page<Scrobble>>>() }
            session.scrobbles.scrobbles = { authorId, _ -> answers.getValue(authorId).await() }
            val latest = latestListens()
            authors.forEach { latest.request(account = key, authorId = it) }
            runCurrent()
            assertEquals(calls("1", "2", "3", "4"), session.scrobbles.calls)
            answers.getValue("1").complete(page(listen))
            runCurrent()
            assertEquals(calls("1", "2", "3", "4", "5"), session.scrobbles.calls)
        }
}
