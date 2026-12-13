package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.protocol.admin.AdminRelay
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The path of the relays. */
private const val RELAY = "/api/v1/pleroma/admin/relay"

/** The actor the tests follow and unfollow. */
private const val ACTOR = "https://relay.example/actor"

class PleromaAdminRelaysTest {
    /** A server answering [body] with [status] on the relay path. */
    private fun server(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = MockApi(mapOf(RELAY to MockAnswer(body = body, status = status)))

    /** The relays of the server [mock]. */
    private fun relaysOf(mock: MockApi) = PleromaAdminRelays(api = mock.client)

    /** What a call that must have worked produced. */
    private fun <T> valueOf(outcome: Outcome<T>): T =
        (outcome as? Outcome.Success)?.value ?: error("Expected a success, got $outcome")

    /** The method and path of this request. */
    private fun HttpRequestData.line() = method to url.encodedPath

    /** The JSON body this mock's only request sent. */
    private fun sentBy(mock: MockApi): TextContent = assertIs<TextContent>(mock.requests.single().body)

    @Test
    fun `lists the relays and which ones accepted`() =
        runTest {
            val mock = server(Fixtures.read("api/admin/relays.json"))

            val relays = valueOf(relaysOf(mock).relays())

            assertEquals(
                listOf(
                    AdminRelay(ACTOR, true),
                    AdminRelay("https://pending.example/relay", false),
                ),
                relays,
            )
            assertEquals(HttpMethod.Get to RELAY, mock.requests.single().line())
        }

    @Test
    fun `follows a relay over https`() =
        runTest {
            val mock = server("""{"actor":"$ACTOR","followed_back":false}""")

            val relay = valueOf(relaysOf(mock).follow("http://relay.example/actor"))

            assertEquals(HttpMethod.Post to RELAY, mock.requests.single().line())
            assertEquals("""{"relay_url":"$ACTOR"}""", sentBy(mock).text)
            assertEquals(AdminRelay(ACTOR, false), relay)
        }

    @Test
    fun `a bare host is sent as an https address`() =
        runTest {
            val mock = server("""{"actor":"$ACTOR","followed_back":false}""")

            val relay = valueOf(relaysOf(mock).follow("relay.example"))

            assertEquals("""{"relay_url":"https://relay.example"}""", sentBy(mock).text)
            assertEquals(AdminRelay(ACTOR, false), relay)
        }

    @Test
    fun `a refused follow passes the server's reason on`() =
        runTest {
            val mock = server("""{"error":"Could not fetch the relay"}""", HttpStatusCode.BadRequest)

            val outcome = relaysOf(mock).follow(ACTOR)

            assertEquals(Outcome.Failure(SessionError.Server(400, "Could not fetch the relay")), outcome)
        }

    @Test
    fun `unfollows a relay with a json body`() =
        runTest {
            val mock = server(""""$ACTOR"""")

            val outcome = relaysOf(mock).unfollow(ACTOR, isForced = false)

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals(HttpMethod.Delete to RELAY, mock.requests.single().line())
            assertEquals("""{"relay_url":"$ACTOR","force":false}""", sentBy(mock).text)
            assertEquals(ContentType.Application.Json, sentBy(mock).contentType)
        }

    @Test
    fun `a forced unfollow says so`() =
        runTest {
            val mock = server(""""$ACTOR"""")

            val outcome = relaysOf(mock).unfollow(ACTOR, isForced = true)

            assertEquals(Outcome.Success(Unit), outcome)
            assertEquals("""{"relay_url":"$ACTOR","force":true}""", sentBy(mock).text)
        }

    @Test
    fun `unfollowing an unknown relay fails`() =
        runTest {
            val mock = server("""{"error":"Not found"}""", HttpStatusCode.BadRequest)

            val outcome = relaysOf(mock).unfollow(ACTOR, isForced = false)

            assertEquals(Outcome.Failure(SessionError.Server(400, "Not found")), outcome)
        }
}
