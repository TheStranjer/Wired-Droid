package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The path of the frontends. */
private const val FRONTENDS = "/api/v1/pleroma/admin/frontends"

/** The path that installs a frontend. */
private const val INSTALL = "$FRONTENDS/install"

/** The path of the config. */
private const val CONFIG = "/api/v1/pleroma/admin/config"

class PleromaAdminFrontendsTest {
    /** The fixture of the frontends. */
    private val list = Fixtures.read("api/admin/frontends.json")

    /** A server answering [body] with [status] on [path]. */
    private fun server(
        path: String,
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(path to MockAnswer(body = body, status = status)))

    /** The frontends of the server [mock]. */
    private fun frontendsOf(mock: MockApi) = PleromaAdminFrontends(api = mock.client)

    /** What a call that must have worked produced. */
    private fun <T> valueOf(outcome: Outcome<T>): T =
        (outcome as? Outcome.Success)?.value ?: error("Expected a success, got $outcome")

    /** The method and path of this request. */
    private fun HttpRequestData.line() = method to url.encodedPath

    /** The JSON text this mock's only request sent. */
    private fun sentBy(mock: MockApi): String = assertIs<TextContent>(mock.requests.single().body).text

    @Test
    fun `lists the frontends the server knows`() =
        runTest {
            val mock = server(FRONTENDS, list)

            val frontends = valueOf(frontendsOf(mock).frontends())

            val (pleromaFe, adminFe) = frontends
            assertEquals(2, frontends.size)
            assertEquals("pleroma-fe", pleromaFe.name)
            assertEquals("stable", pleromaFe.ref)
            assertTrue(pleromaFe.isInstalled)
            assertEquals(listOf("stable"), pleromaFe.installedRefs)
            assertEquals("https://git.pleroma.social/pleroma/pleroma-fe", pleromaFe.repository)
            assertEquals("admin-fe", adminFe.name)
            assertFalse(adminFe.isInstalled)
            assertEquals(emptyList(), adminFe.installedRefs)
            assertEquals(HttpMethod.Get to FRONTENDS, mock.requests.single().line())
        }

    @Test
    fun `installs a frontend at a version`() =
        runTest {
            val mock = server(INSTALL, list)

            val frontends = valueOf(frontendsOf(mock).install("admin-fe", "stable"))

            assertEquals(HttpMethod.Post to INSTALL, mock.requests.single().line())
            assertEquals("""{"name":"admin-fe","ref":"stable"}""", sentBy(mock))
            assertEquals(listOf("pleroma-fe", "admin-fe"), frontends.map { it.name })
        }

    @Test
    fun `installs a frontend's default version`() =
        runTest {
            val mock = server(INSTALL, list)

            val frontends = valueOf(frontendsOf(mock).install("admin-fe", null))

            assertEquals("""{"name":"admin-fe"}""", sentBy(mock))
            assertEquals(2, frontends.size)
        }

    @Test
    fun `a failed install passes the server's reason on`() =
        runTest {
            val mock = server(INSTALL, """{"error":"Could not download"}""", HttpStatusCode.BadRequest)

            val outcome = frontendsOf(mock).install("admin-fe", "stable")

            assertEquals(Outcome.Failure(SessionError.Server(400, "Could not download")), outcome)
        }

    @Test
    fun `makes a frontend primary through the config`() =
        runTest {
            val mock = server(CONFIG, """{"configs":[]}""")

            val outcome = frontendsOf(mock).makePrimary("pleroma-fe", "stable")

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(HttpMethod.Post to CONFIG, mock.requests.single().line())
            assertEquals(
                """{"configs":[{"group":":pleroma","key":":frontends",""" +
                    """"value":[{"tuple":[":primary",{"name":"pleroma-fe","ref":"stable"}]}]}]}""",
                sentBy(mock),
            )
        }

    @Test
    fun `a server without database config refuses`() =
        runTest {
            val reason = "To use this endpoint you need to enable configuration from database."
            val mock = server(CONFIG, """{"error":"$reason"}""", HttpStatusCode.BadRequest)

            val outcome = frontendsOf(mock).makePrimary("pleroma-fe", "stable")

            assertEquals(Outcome.Failure(SessionError.Server(400, reason)), outcome)
        }
}
