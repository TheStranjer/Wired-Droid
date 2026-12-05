package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ActivityPubScrobblesTest {
    private val postPath = "/api/v1/pleroma/scrobble"
    private val listPath = "/api/v1/pleroma/accounts/BCmW4CkoUvZOga1NLM/scrobbles"
    private val link = "https://www.youtube.com/watch?v=yhZm0OvWb_s"

    private fun scrobbles(
        answers: Map<String, MockAnswer>,
        capabilities: Capabilities = Capabilities(setOf(Capability.Scrobbles)),
    ): Pair<MockApi, ActivityPubScrobbles> {
        val mock = MockApi(answers)
        return mock to ActivityPubScrobbles(api = mock.client, account = mock.account, capabilities = capabilities)
    }

    private fun posting(): Pair<MockApi, ActivityPubScrobbles> =
        scrobbles(mapOf(postPath to MockAnswer(body = Fixtures.read("api/scrobble.json"))))

    private fun sentJson(mock: MockApi): JsonElement =
        ApiJson.parseToJsonElement(assertIs<TextContent>(mock.requests.single().body).text)

    @Test
    fun `posts a full draft and maps the answer`() =
        runTest {
            val (mock, api) = posting()
            val draft =
                ScrobbleDraft(
                    title = "Duvet",
                    artist = "bôa",
                    album = "Twilight",
                    lengthMillis = 205_000,
                    externalLink = link,
                    source = "Spotify",
                    visibility = Visibility.Unlisted,
                )

            val scrobble = assertIs<Outcome.Success<Scrobble>>(api.scrobble(draft)).value

            assertEquals("BD5MK95xELQiz2I7f6", scrobble.id)
            assertEquals(Handle("erin", "example.social"), scrobble.account.handle)
            assertEquals("Duvet", scrobble.title)
            assertEquals("bôa", scrobble.artist)
            assertEquals("Twilight", scrobble.album)
            assertEquals(205_000L, scrobble.lengthMillis)
            assertEquals(link, scrobble.externalLink)
            assertEquals(Instant.parse("2026-12-03T20:34:04Z"), scrobble.createdAt)
            assertEquals(HttpMethod.Post, mock.requests.single().method)
            assertEquals(postPath, mock.path())
            assertEquals(
                buildJsonObject {
                    put("title", "Duvet")
                    put("artist", "bôa")
                    put("album", "Twilight")
                    put("length", 205_000L)
                    put("externalLink", link)
                    put("source", "Spotify")
                    put("visibility", "unlisted")
                },
                sentJson(mock),
            )
        }

    @Test
    fun `leaves blank fields out`() =
        runTest {
            val (mock, api) = posting()

            assertIs<Outcome.Success<Scrobble>>(api.scrobble(ScrobbleDraft(title = "x", source = " ")))

            assertEquals(
                buildJsonObject {
                    put("title", "x")
                    put("visibility", "public")
                },
                sentJson(mock),
            )
        }

    @Test
    fun `sends each visibility by its wire name`() =
        runTest {
            val names = mapOf(Visibility.FollowersOnly to "private", Visibility.Direct to "direct")
            names.forEach { (visibility, name) ->
                val (mock, api) = posting()

                assertIs<Outcome.Success<Scrobble>>(api.scrobble(ScrobbleDraft(title = "x", visibility = visibility)))

                assertEquals(
                    buildJsonObject {
                        put("title", "x")
                        put("visibility", name)
                    },
                    sentJson(mock),
                )
            }
        }

    @Test
    fun `refuses a local only listen without a request`() =
        runTest {
            val (mock, api) = posting()

            val outcome = api.scrobble(ScrobbleDraft(title = "x", visibility = Visibility.LocalOnly))

            assertEquals(Outcome.Failure(SessionError.Unsupported(null)), outcome)
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `refuses without the capability`() =
        runTest {
            val (mock, api) = scrobbles(answers = emptyMap(), capabilities = Capabilities.NONE)
            val refused = Outcome.Failure(SessionError.Unsupported(Capability.Scrobbles))

            assertEquals(refused, api.scrobble(ScrobbleDraft(title = "x")))
            assertEquals(refused, api.scrobbles("1", null))
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `lists an account's listens with paging`() =
        runTest {
            val answer =
                MockAnswer(
                    body = Fixtures.read("api/scrobbles.json"),
                    link = """<https://example.social$listPath?max_id=BCnB17XOHHPz0gfiLY>; rel="next"""",
                )
            val (mock, api) = scrobbles(mapOf(listPath to answer))

            val outcome = api.scrobbles("BCmW4CkoUvZOga1NLM", null)

            val listens = assertIs<Outcome.Success<Page<Scrobble>>>(outcome).value
            assertEquals(2, listens.items.size)
            val second = listens.items[1]
            assertNull(second.artist)
            assertNull(second.album)
            assertNull(second.lengthMillis)
            assertEquals("https://example.com/song", second.externalLink)
            assertNotNull(listens.next)
            assertEquals(listPath, mock.path())
            assertEquals("20", mock.parameters()["limit"])
        }

    @Test
    fun `asks for the given number of listens`() =
        runTest {
            val (mock, api) = scrobbles(mapOf(listPath to MockAnswer(body = Fixtures.read("api/scrobbles.json"))))

            val outcome = api.scrobbles("BCmW4CkoUvZOga1NLM", null, limit = 1)

            assertIs<Outcome.Success<Page<Scrobble>>>(outcome)
            assertEquals("1", mock.parameters()["limit"])
            assertEquals(listPath, mock.path())
        }

    @Test
    fun `a server failure passes through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.InternalServerError)
            val (_, api) = scrobbles(mapOf(postPath to failing, listPath to failing))
            val failure = Outcome.Failure(SessionError.Server(500, "Internal Server Error"))

            assertEquals(failure, api.scrobble(ScrobbleDraft(title = "x")))
            assertEquals(failure, api.scrobbles("BCmW4CkoUvZOga1NLM", null))
        }
}
