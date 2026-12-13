package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminLogEntry
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The path of the moderation log. */
private const val LOG = "/api/v1/pleroma/admin/moderation_log"

class PleromaAdminModerationLogTest {
    /** A server answering [body] with [status] on the log path. */
    private fun server(
        body: String = """{"items":[],"total":0}""",
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(LOG to MockAnswer(body = body, status = status)))

    /** What the log of the server [mock] answers for [search] from [cursor]. */
    private suspend fun entriesOf(
        mock: MockApi,
        search: String? = null,
        cursor: Cursor? = null,
    ) = PleromaAdminModerationLog(api = mock.client).entries(search, cursor)

    /** The page [outcome] holds. */
    private fun pageOf(outcome: Outcome<Page<AdminLogEntry>>) =
        assertIs<Outcome.Success<Page<AdminLogEntry>>>(outcome).value

    @Test
    fun `reads a page of the log`() =
        runTest {
            val mock = server(Fixtures.read("api/admin/moderation-log.json"))

            val page = pageOf(entriesOf(mock))

            assertEquals(2, page.items.size)
            assertEquals(
                AdminLogEntry(
                    id = "1043",
                    message = "@admin deactivated users: @spammer",
                    action = "deactivate",
                    actor = "admin",
                    time = Instant.fromEpochSeconds(1_765_540_800),
                ),
                page.items.first(),
            )
            assertEquals("0193f0c2-7b1e-7c3a-9b5d-2f1e0a1b2c3d", page.items.last().id)
            assertEquals("relay_follow", page.items.last().action)
            assertNull(page.next)
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(LOG, mock.path())
            assertEquals("1", mock.parameters()["page"])
            assertEquals("50", mock.parameters()["page_size"])
            assertNull(mock.parameters()["search"])
        }

    @Test
    fun `searches the log`() =
        runTest {
            val mock = server()

            val page = pageOf(entriesOf(mock, search = "  spammer "))

            assertTrue(page.items.isEmpty())
            assertEquals("spammer", mock.parameters()["search"])
        }

    @Test
    fun `a blank search is left out`() =
        runTest {
            val mock = server()

            val page = pageOf(entriesOf(mock, search = "  "))

            assertTrue(page.items.isEmpty())
            assertNull(mock.parameters()["search"])
        }

    @Test
    fun `follows the page cursor and knows when more remain`() =
        runTest {
            val mock = server("""{"items":[],"total":120}""")

            val page = pageOf(entriesOf(mock, cursor = Cursor("page=2")))

            assertEquals("2", mock.parameters()["page"])
            assertEquals(Cursor("page=3"), page.next)
        }

    @Test
    fun `an entry without action or actor reads as empty`() =
        runTest {
            val mock = server("""{"items":[{"id":5,"data":{"actor":"9"},"message":"x"}],"total":1}""")

            val entry = pageOf(entriesOf(mock)).items.single()

            assertEquals("", entry.action)
            assertNull(entry.actor)
            assertEquals(Instant.fromEpochSeconds(0), entry.time)
        }

    @Test
    fun `a refused read fails`() =
        runTest {
            val mock = server("""{"error":"Forbidden"}""", HttpStatusCode.Forbidden)

            assertEquals(Outcome.Failure(SessionError.Forbidden), entriesOf(mock))
        }
}
