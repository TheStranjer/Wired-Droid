package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.connected.READ_DWELL
import zone.thewired.droid.core.data.connected.SeenPost
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** How the server's Connected pages are changed by what the reader has seen. */
class SeenSinkingLoaderTest {
    /** Prints the breadcrumbs of a failing test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The cursor of the server's second page. */
    private val second = Cursor("2")

    /** What the fake server answers, by cursor: two pages, the second the last. */
    private val pages: MutableMap<Cursor?, Outcome<Page<Post>>> =
        mutableMapOf(
            null to page("1", "2", "3", next = second),
            second to page("4", "5", next = null),
        )

    /** What the reader has seen: post 2 only glanced at, post 5 read. */
    private val seen: MutableMap<String, SeenPost> =
        mutableMapOf("2" to seenFor(1.seconds), "5" to seenFor(READ_DWELL))

    /** How often the seen posts were read. */
    private var reads = 0

    /** A server page of the posts [ids]. */
    private fun page(
        vararg ids: String,
        next: Cursor?,
    ): Outcome<Page<Post>> = Outcome.Success(Page(ids.map { SampleData.post(it) }, next = next, previous = null))

    /** A post in view for [dwell]. */
    private fun seenFor(dwell: Duration): SeenPost =
        SeenPost(firstSeenAt = Instant.fromEpochMilliseconds(0), dwell = dwell)

    /** A loader over the fake server for a reader who chose [consent]. */
    private fun loader(consent: ConnectedConsent? = ConnectedConsent.Connected): SeenSinkingLoader =
        SeenSinkingLoader(
            fetch = { cursor -> pages.getValue(cursor) },
            consent = { consent },
            seenLately = {
                reads += 1
                seen.toMap()
            },
            debug = { diagnostics.log.log(level = LogLevel.Debug, tag = "SeenSinkingLoaderTest", message = it) },
        )

    /** The ids of the page of [loader] at [cursor], which must load, and the cursor it leads to. */
    private suspend fun load(
        loader: SeenSinkingLoader,
        cursor: Cursor? = null,
    ): Pair<List<String>, Cursor?> {
        val page = assertIs<Outcome.Success<Page<Post>>>(loader.load(cursor)).value
        return page.items.map { it.id } to page.next
    }

    @Test
    fun `a seen post waits for the last page and a read one is dropped`() =
        runTest {
            val loader = loader()

            assertEquals(listOf("1", "3") to second, load(loader))
            assertEquals(listOf("4", "2") to null, load(loader, second))
            assertEquals(1, reads)
        }

    @Test
    fun `a post the reader acted on is left out even when never seen`() =
        runTest {
            seen.clear()
            val acted = SampleData.post("a").copy(isFavourited = true)
            pages[null] = Outcome.Success(Page(listOf(acted, SampleData.post("b")), next = null, previous = null))

            assertEquals(listOf("b") to null, load(loader()))
        }

    @Test
    fun `an acted-on post is left out of a later page too`() =
        runTest {
            val acted = SampleData.post("4").copy(isFavourited = true)
            pages[second] = Outcome.Success(Page(listOf(acted, SampleData.post("6")), next = null, previous = null))
            val loader = loader()

            assertEquals(listOf("1", "3") to second, load(loader))
            assertEquals(listOf("6", "2") to null, load(loader, second))
        }

    @Test
    fun `a page that is all seen is empty and leads on`() =
        runTest {
            pages[null] = page("2", "5", next = second)

            val loader = loader()

            assertEquals(emptyList<String>() to second, load(loader))
            assertEquals(listOf("4", "2") to null, load(loader, second))
        }

    @Test
    fun `a new refresh reads the seen posts again and forgets those held back`() =
        runTest {
            val loader = loader()
            val _ = load(loader)
            seen.clear()

            assertEquals(listOf("1", "2", "3") to second, load(loader))
            assertEquals(listOf("4", "5") to null, load(loader, second))
            assertEquals(2, reads)
        }

    @Test
    fun `other consents get the server's pages unchanged`() =
        runTest {
            listOf(ConnectedConsent.Learning, ConnectedConsent.Off, null).forEach { consent ->
                val loader = loader(consent)

                assertEquals(listOf("1", "2", "3") to second, load(loader))
                assertEquals(listOf("4", "5") to null, load(loader, second))
            }
            assertEquals(0, reads)
        }

    @Test
    fun `a failed page is passed on and a retry goes on from what was held`() =
        runTest {
            val loader = loader()
            val _ = load(loader)
            val last = pages.getValue(second)
            pages[second] = Outcome.Failure(SessionError.NotFound)

            assertEquals(Outcome.Failure(SessionError.NotFound), loader.load(second))
            pages[second] = last
            assertEquals(listOf("4", "2") to null, load(loader, second))
        }
}
