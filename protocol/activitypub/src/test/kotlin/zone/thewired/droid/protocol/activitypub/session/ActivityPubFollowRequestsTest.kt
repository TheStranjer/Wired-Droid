package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityPubFollowRequestsTest {
    private val notFound = Outcome.Failure(SessionError.NotFound)

    @Test
    fun `lists the accounts that wait`() =
        runTest {
            val link =
                """<https://example.social/api/v1/follow_requests?max_id=37>; rel="next", """ +
                    """<https://example.social/api/v1/follow_requests?since_id=38>; rel="prev""""
            val server = listing(fixture("api/follow-requests-mastodon.json").copy(link = link))

            val page = page(over(server).followRequests(null))

            val author = page.items.single()
            assertEquals("117672831989763789", author.id)
            assertEquals(Handle("wanda", "wired1.test"), author.handle)
            assertEquals("Wanda :wiredcat: Avatar", author.displayName)
            assertEquals(listOf("wiredcat"), author.emojis.map { it.shortcode })
            assertTrue(assertNotNull(page.next).value.contains("max_id=37"))
            assertTrue(assertNotNull(page.previous).value.contains("since_id=38"))
            val request = server.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://example.social/api/v1/follow_requests?limit=20", request.url.toString())
        }

    @Test
    fun `an empty answer is an empty page without cursors`() =
        runTest {
            val server = listing(fixture("api/follow-requests-empty.json"))

            val page = page(over(server).followRequests(null))

            assertTrue(page.items.isEmpty())
            assertNull(page.next)
            assertNull(page.previous)
        }

    @Test
    fun `the next page goes to the cursor`() =
        runTest {
            val server = listing(fixture("api/follow-requests-empty.json"))

            val page = page(over(server).followRequests(Cursor("max_id=37")))

            assertTrue(page.items.isEmpty())
            assertEquals("37", server.parameters()["max_id"])
            assertEquals("20", server.parameters()["limit"])
        }

    @Test
    fun `authorizes a request`() =
        runTest {
            val server = answering("authorize", MockServer.MockAnswer(body = "{}"))

            val outcome = over(server).authorizeFollowRequest(ACCOUNT_ID)

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(HttpMethod.Post, server.requests.single().method)
            assertEquals("/api/v1/follow_requests/117672831989763789/authorize", server.path())
        }

    @Test
    fun `rejects a request`() =
        runTest {
            val server = answering("reject", MockServer.MockAnswer(body = "{}"))

            val outcome = over(server).rejectFollowRequest(ACCOUNT_ID)

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(HttpMethod.Post, server.requests.single().method)
            assertEquals("/api/v1/follow_requests/117672831989763789/reject", server.path())
        }

    @Test
    fun `a request that no longer waits is not found`() =
        runTest {
            val gone = MockServer.MockAnswer(body = "", status = HttpStatusCode.NotFound)

            assertEquals(notFound, over(answering("authorize", gone)).authorizeFollowRequest(ACCOUNT_ID))
            assertEquals(notFound, over(answering("reject", gone)).rejectFollowRequest(ACCOUNT_ID))
        }

    @Test
    fun `a failing list passes the error through`() =
        runTest {
            val server = listing(MockServer.MockAnswer(body = "", status = HttpStatusCode.InternalServerError))

            val outcome = over(server).followRequests(null)

            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
        }

    /** A server that answers the list of waiting requests with [answer]. */
    private fun listing(answer: MockServer.MockAnswer) = MockServer.MockApi(mapOf(LIST_PATH to answer))

    /** A server that answers [action] on the request of [ACCOUNT_ID] with [answer]. */
    private fun answering(
        action: String,
        answer: MockServer.MockAnswer,
    ) = MockServer.MockApi(mapOf("$LIST_PATH/$ACCOUNT_ID/$action" to answer))

    /** Notifications over [server]. */
    private fun over(server: MockServer.MockApi) =
        ActivityPubNotifications(server.client, server.account, Capabilities.NONE)

    /** A successful answer holding the fixture at [path]. */
    private fun fixture(path: String) = MockServer.MockAnswer(body = Fixtures.read(path))

    /** The page [outcome] holds; fails the test when it is not a success. */
    private fun page(outcome: Outcome<Page<Author>>): Page<Author> =
        assertIs<Outcome.Success<Page<Author>>>(outcome).value

    private companion object {
        const val LIST_PATH = "/api/v1/follow_requests"
        const val ACCOUNT_ID = "117672831989763789"
    }
}
