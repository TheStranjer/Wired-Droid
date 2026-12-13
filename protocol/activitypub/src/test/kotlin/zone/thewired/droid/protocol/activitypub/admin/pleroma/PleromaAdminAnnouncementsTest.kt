package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The path of the announcements. */
private const val ANNOUNCEMENTS = "/api/v1/pleroma/admin/announcements"

/** The path of the announcement `AbC123`. */
private const val ONE = "$ANNOUNCEMENTS/AbC123"

class PleromaAdminAnnouncementsTest {
    /** The draft the tests send. */
    private val draft =
        AdminAnnouncementDraft(text = " Maintenance tonight ", startsAt = Instant.parse("2026-12-24T18:00:00Z"))

    /** The fixture of one announcement. */
    private val one = Fixtures.read("api/admin/announcement.json")

    /** A server answering [body] with [status] on [path]. */
    private fun server(
        path: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(path to MockAnswer(body = body, status = status)))

    /** The announcements of the server [mock]. */
    private fun announcementsOf(mock: MockApi) = PleromaAdminAnnouncements(api = mock.client)

    /** What a call that must have worked produced. */
    private fun <T> valueOf(outcome: Outcome<T>): T =
        (outcome as? Outcome.Success)?.value ?: error("Expected a success, got $outcome")

    /** The method and path of this request. */
    private fun HttpRequestData.line() = method to url.encodedPath

    @Test
    fun `lists announcements with their raw text and times`() =
        runTest {
            val mock = server(ANNOUNCEMENTS, Fixtures.read("api/admin/announcements.json"))

            val page = valueOf(announcementsOf(mock).announcements(null))

            val (first, second) = page.items
            assertEquals(2, page.items.size)
            assertEquals("Maintenance tonight", first.text)
            assertEquals(Instant.parse("2026-12-24T18:00:00Z"), first.startsAt)
            assertNull(first.endsAt)
            assertFalse(first.isAllDay)
            assertEquals("Welcome all", second.text)
            assertEquals(Instant.parse("2026-12-01T00:00:00Z"), second.startsAt)
            assertEquals(Instant.parse("2026-12-31T00:00:00Z"), second.endsAt)
            assertTrue(second.isAllDay)
            assertEquals(HttpMethod.Get to ANNOUNCEMENTS, mock.requests.single().line())
            assertEquals("20", mock.parameters()["limit"])
            assertNull(mock.parameters()["offset"])
            assertNull(page.next)
        }

    @Test
    fun `a full page points at the next offset`() =
        runTest {
            val body = List(20) { """{"id":"$it"}""" }.joinToString(",", "[", "]")
            val mock = server(ANNOUNCEMENTS, body)

            val page = valueOf(announcementsOf(mock).announcements(Cursor("offset=20")))

            assertEquals("20", mock.parameters()["offset"])
            assertEquals(Cursor("offset=40"), page.next)
        }

    @Test
    fun `reads one announcement`() =
        runTest {
            val mock = server(ONE, one)

            val announcement = valueOf(announcementsOf(mock).announcement("AbC123"))

            assertEquals("AbC123", announcement.id)
            assertEquals(HttpMethod.Get to ONE, mock.requests.single().line())
        }

    @Test
    fun `posts an announcement with every field`() =
        runTest {
            val mock = server(ANNOUNCEMENTS, one)

            val announcement = valueOf(announcementsOf(mock).create(draft))

            assertEquals(HttpMethod.Post to ANNOUNCEMENTS, mock.requests.single().line())
            assertEquals(
                """{"content":"Maintenance tonight","starts_at":"2026-12-24T18:00:00Z",""" +
                    """"ends_at":null,"all_day":false}""",
                assertIs<TextContent>(mock.requests.single().body).text,
            )
            assertEquals("AbC123", announcement.id)
            assertEquals(Instant.parse("2026-12-20T10:00:00Z"), announcement.publishedAt)
        }

    @Test
    fun `a blank announcement is refused`() =
        runTest {
            val body = """{"errors":{"content":["can't be blank"]}}"""
            val mock = server(ANNOUNCEMENTS, body, HttpStatusCode.BadRequest)

            val outcome = announcementsOf(mock).create(AdminAnnouncementDraft(" "))

            val failure = assertIs<Outcome.Failure>(outcome)
            assertEquals(400, assertIs<SessionError.Server>(failure.error).status)
        }

    @Test
    fun `updates an announcement and reads it again`() =
        runTest {
            val mock = server(ONE, one)

            val announcement = valueOf(announcementsOf(mock).update("AbC123", draft))

            assertEquals(listOf(HttpMethod.Patch, HttpMethod.Get), mock.requests.map { it.method })
            assertEquals("Maintenance tonight", announcement.text)
        }

    @Test
    fun `a failed update does not read again`() =
        runTest {
            val mock = server(ONE, """{"error":"Not found"}""", HttpStatusCode.NotFound)

            assertEquals(Outcome.Failure(SessionError.NotFound), announcementsOf(mock).update("AbC123", draft))
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `deletes an announcement`() =
        runTest {
            val mock = server(ONE, "{}")

            assertEquals(Outcome.Success(Unit), announcementsOf(mock).delete("AbC123"))
            assertEquals(HttpMethod.Delete to ONE, mock.requests.single().line())
        }
}
