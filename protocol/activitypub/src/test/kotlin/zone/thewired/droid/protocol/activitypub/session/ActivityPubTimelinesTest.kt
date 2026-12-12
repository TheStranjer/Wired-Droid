package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Marker
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.PostThread
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.ContextEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.SAMPLE_HOST
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toThread
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The path of the Connected timeline. */
private const val CONNECTED = "/api/v1/wired/timelines/connected"

/** The path of the trending posts. */
private const val TRENDING = "/api/v1/trends/statuses"

class ActivityPubTimelinesTest {
    private val home = Fixtures.read("api/timeline-home.json")
    private val link =
        """<https://example.social/api/v1/timelines/home?max_id=100>; rel="next", """ +
            """<https://example.social/api/v1/timelines/home?min_id=200>; rel="prev""""
    private val expectedPosts =
        ApiJson.decodeFromString<List<StatusEntity>>(home).map { it.toPost(SAMPLE_HOST) }

    private fun over(mock: MockApi): ActivityPubTimelines =
        ActivityPubTimelines(mock.client, mock.account, Capabilities(setOf(Capability.HomeMarker)))

    private fun discovering(mock: MockApi): ActivityPubTimelines =
        ActivityPubTimelines(
            mock.client,
            mock.account,
            Capabilities(setOf(Capability.ConnectedTimeline, Capability.TrendingPosts)),
        )

    @Test
    fun `the home marker goes through the markers endpoint`() =
        runTest {
            val mock = MockApi(mapOf(MARKERS_PATH to MockAnswer(body = Fixtures.read("api/markers-home-wired.json"))))
            val timelines = over(mock)
            val read = timelines.homeMarker()
            assertEquals(Outcome.Success(Marker(lastReadId = "113560000000000009", version = 4)), read)
            assertEquals(read, timelines.saveHomeMarker("113560000000000010"))
            assertEquals(listOf(HttpMethod.Get, HttpMethod.Post), mock.requests.map { it.method })
        }

    private fun timelines(
        path: String,
        answer: MockAnswer = MockAnswer(body = home),
    ): Pair<MockApi, ActivityPubTimelines> {
        val mock = MockApi(mapOf(path to answer))
        return mock to over(mock)
    }

    private suspend fun page(
        kind: TimelineKind,
        path: String,
        cursor: Cursor? = null,
    ): Pair<MockApi, Outcome<Page<Post>>> {
        val (mock, timelines) = timelines(path)
        return mock to timelines.timeline(kind, cursor)
    }

    @Test
    fun `home reads the home timeline with a page size and maps the posts and cursors`() =
        runTest {
            val (mock, timelines) = timelines("/api/v1/timelines/home", MockAnswer(body = home, link = link))
            val outcome = timelines.timeline(TimelineKind.Home, cursor = null)
            val request = mock.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals(setOf("limit"), mock.parameters().names())
            assertEquals("20", mock.parameters()["limit"])
            assertEquals(
                Outcome.Success(
                    Page(items = expectedPosts, next = Cursor("max_id=100"), previous = Cursor("min_id=200")),
                ),
                outcome,
            )
        }

    @Test
    fun `a boost in the timeline carries its boost and the boosted post`() =
        runTest {
            val (_, outcome) = page(TimelineKind.Home, "/api/v1/timelines/home")
            val posts = assertIs<Outcome.Success<Page<Post>>>(outcome).value.items
            assertEquals(3, posts.size)
            assertNull(posts[0].boost)
            assertEquals("111000000000000028", posts[2].id)
            val boost = assertNotNull(posts[2].boost)
            assertEquals("111000000000000031", boost.id)
            assertEquals("ada", boost.by.handle.user)
        }

    @Test
    fun `local adds the local flag`() =
        runTest {
            val (mock, outcome) = page(TimelineKind.Local, "/api/v1/timelines/public")
            assertIs<Outcome.Success<Page<Post>>>(outcome)
            val parameters = mock.parameters()
            assertEquals("true", parameters["local"])
            assertEquals("20", parameters["limit"])
        }

    @Test
    fun `federated reads the public timeline without the local flag`() =
        runTest {
            val (mock, outcome) = page(TimelineKind.Federated, "/api/v1/timelines/public")
            assertIs<Outcome.Success<Page<Post>>>(outcome)
            val parameters = mock.parameters()
            assertNull(parameters["local"])
            assertEquals("20", parameters["limit"])
        }

    @Test
    fun `bookmarks reads the bookmarks`() =
        runTest {
            val (mock, outcome) = page(TimelineKind.Bookmarks, "/api/v1/bookmarks")
            assertIs<Outcome.Success<Page<Post>>>(outcome)
            assertEquals("/api/v1/bookmarks", mock.path())
            assertEquals("20", mock.parameters()["limit"])
        }

    @Test
    fun `a hashtag name is url encoded in the path`() =
        runTest {
            val (mock, outcome) = page(TimelineKind.Hashtag("café lovers"), "/api/v1/timelines/tag/caf%C3%A9%20lovers")
            assertIs<Outcome.Success<Page<Post>>>(outcome)
            assertEquals("/api/v1/timelines/tag/caf%C3%A9%20lovers", mock.path())
        }

    @Test
    fun `reads a list timeline`() =
        runTest {
            val list = Fixtures.read("api/timeline-list.json")
            val (mock, timelines) = timelines("/api/v1/timelines/list/7", MockAnswer(body = list))
            val outcome = timelines.timeline(TimelineKind.List("7", "friends"), cursor = null)
            assertEquals("/api/v1/timelines/list/7", mock.path())
            assertEquals("20", mock.parameters()["limit"])
            val expected = ApiJson.decodeFromString<List<StatusEntity>>(list).map { it.toPost(SAMPLE_HOST) }
            assertEquals(Outcome.Success(Page(items = expected, next = null, previous = null)), outcome)
        }

    @Test
    fun `a cursor is added to the query`() =
        runTest {
            val (mock, outcome) = page(TimelineKind.Home, "/api/v1/timelines/home", Cursor("max_id=100"))
            assertIs<Outcome.Success<Page<Post>>>(outcome)
            val parameters = mock.parameters()
            assertEquals("100", parameters["max_id"])
            assertEquals("20", parameters["limit"])
        }

    @Test
    fun `a failing timeline is passed through`() =
        runTest {
            val failing =
                MockAnswer(body = """{"error":"Down for maintenance"}""", status = HttpStatusCode.InternalServerError)
            val (_, timelines) = timelines("/api/v1/timelines/home", failing)
            assertEquals(
                Outcome.Failure(SessionError.Server(status = 500, message = "Down for maintenance")),
                timelines.timeline(TimelineKind.Home, cursor = null),
            )
        }

    @Test
    fun `post reads one status and maps it, for every server family`() =
        runTest {
            listOf("api/status-plain.json", "api/status-reactions.json", "api/quote-wired.json").forEach { fixture ->
                val (mock, timelines) = timelines("/api/v1/statuses/1", MockAnswer(body = Fixtures.read(fixture)))
                val outcome = timelines.post("1")
                val expected = ApiJson.decodeFromString<StatusEntity>(Fixtures.read(fixture)).toPost(SAMPLE_HOST)
                assertEquals(Outcome.Success(expected), outcome, fixture)
                assertEquals(1, mock.requests.size, fixture)
                assertEquals("/api/v1/statuses/1", mock.path(), fixture)
                val post = assertIs<Outcome.Success<Post>>(outcome).value
                assertTrue(post.id.isNotBlank(), fixture)
                assertTrue(post.content.isNotBlank(), fixture)
            }
        }

    @Test
    fun `post url-encodes the id in the path`() =
        runTest {
            val path = "/api/v1/statuses/caf%C3%A9%201"
            val (mock, timelines) = timelines(path, MockAnswer(body = Fixtures.read("api/status-plain.json")))
            assertIs<Outcome.Success<Post>>(timelines.post("café 1"))
            assertEquals(path, mock.path())
        }

    @Test
    fun `post passes a failure through`() =
        runTest {
            val missing = MockAnswer(body = "", status = HttpStatusCode.NotFound)
            val (_, timelines) = timelines("/api/v1/statuses/1", missing)
            assertEquals(Outcome.Failure(SessionError.NotFound), timelines.post("1"))
        }

    @Test
    fun `thread reads the focus then its context and maps both`() =
        runTest {
            val focusPath = "/api/v1/statuses/111222333444555666"
            val mock =
                MockApi(
                    mapOf(
                        focusPath to MockAnswer(body = Fixtures.read("api/status-plain.json")),
                        "$focusPath/context" to MockAnswer(body = Fixtures.read("api/context.json")),
                    ),
                )
            val outcome = over(mock).thread("111222333444555666")
            val focusEntity = ApiJson.decodeFromString<StatusEntity>(Fixtures.read("api/status-plain.json"))
            val contextEntity = ApiJson.decodeFromString<ContextEntity>(Fixtures.read("api/context.json"))
            val expected: PostThread = contextEntity.toThread(focusEntity.toPost(SAMPLE_HOST), SAMPLE_HOST)
            assertEquals(Outcome.Success(expected), outcome)
            assertEquals(listOf(focusPath, "$focusPath/context"), mock.requests.map { it.url.encodedPath })
            assertEquals(2, expected.ancestors.size)
            assertEquals(1, expected.descendants.size)
        }

    @Test
    fun `thread fails with the focus failure and never asks for the context`() =
        runTest {
            val mock = MockApi(mapOf("/api/v1/statuses/1" to MockAnswer(body = "", status = HttpStatusCode.NotFound)))
            val outcome = over(mock).thread("1")
            assertEquals(Outcome.Failure(SessionError.NotFound), outcome)
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `thread fails when only the context fails`() =
        runTest {
            val mock =
                MockApi(
                    mapOf(
                        "/api/v1/statuses/1" to MockAnswer(body = Fixtures.read("api/status-plain.json")),
                        "/api/v1/statuses/1/context" to
                            MockAnswer(body = "", status = HttpStatusCode.InternalServerError),
                    ),
                )
            val outcome = over(mock).thread("1")
            assertEquals(Outcome.Failure(SessionError.Server(status = 500, message = "Internal Server Error")), outcome)
            assertEquals(2, mock.requests.size)
        }

    @Test
    fun `connected reads the connected timeline with a page size`() =
        runTest {
            val mock = MockApi(mapOf(CONNECTED to MockAnswer(body = home)))
            val outcome = discovering(mock).timeline(TimelineKind.Connected, null)
            assertEquals(expectedPosts, assertIs<Outcome.Success<Page<Post>>>(outcome).value.items)
            assertEquals(CONNECTED, mock.path())
            assertEquals("20", mock.parameters()["limit"])
        }

    @Test
    fun `connected follows the snapshot link and has no previous page`() =
        runTest {
            val answer =
                MockAnswer(
                    body = home,
                    link = """<https://example.social$CONNECTED?page=abc&offset=20&limit=20>; rel="next"""",
                )
            val first = discovering(MockApi(mapOf(CONNECTED to answer))).timeline(TimelineKind.Connected, null)
            val page = assertIs<Outcome.Success<Page<Post>>>(first).value
            val cursor = Cursor("page=abc&offset=20&limit=20")
            assertEquals(cursor, page.next)
            assertNull(page.previous)

            val mock = MockApi(mapOf(CONNECTED to MockAnswer(body = home)))
            val second = discovering(mock).timeline(TimelineKind.Connected, cursor)
            assertIs<Outcome.Success<Page<Post>>>(second)
            val parameters = mock.parameters()
            assertEquals("abc", parameters["page"])
            assertEquals("20", parameters["offset"])
            assertEquals("20", parameters["limit"])
        }

    @Test
    fun `an expired connected snapshot fails with the server's status`() =
        runTest {
            val expired = MockAnswer(body = """{"error":"snapshot expired"}""", status = HttpStatusCode.Gone)
            val timelines = discovering(MockApi(mapOf(CONNECTED to expired)))
            assertEquals(
                Outcome.Failure(SessionError.Server(status = 410, message = "snapshot expired")),
                timelines.timeline(TimelineKind.Connected, null),
            )
        }

    @Test
    fun `trending reads the trending posts with a page size`() =
        runTest {
            val mock = MockApi(mapOf(TRENDING to MockAnswer(body = home)))
            val outcome = discovering(mock).timeline(TimelineKind.Trending, null)
            assertEquals(expectedPosts, assertIs<Outcome.Success<Page<Post>>>(outcome).value.items)
            assertEquals(TRENDING, mock.path())
            assertEquals("20", mock.parameters()["limit"])
        }

    @Test
    fun `trending follows the offset link`() =
        runTest {
            val answer =
                MockAnswer(body = home, link = """<https://example.social$TRENDING?offset=20&limit=20>; rel="next"""")
            val outcome = discovering(MockApi(mapOf(TRENDING to answer))).timeline(TimelineKind.Trending, null)
            assertEquals(Cursor("offset=20&limit=20"), assertIs<Outcome.Success<Page<Post>>>(outcome).value.next)
        }

    @Test
    fun `a server without them refuses connected and trending without a request`() =
        runTest {
            val mock = MockApi(emptyMap())
            val timelines = over(mock)
            assertEquals(
                Outcome.Failure(SessionError.Unsupported(capability = Capability.ConnectedTimeline)),
                timelines.timeline(TimelineKind.Connected, null),
            )
            assertEquals(
                Outcome.Failure(SessionError.Unsupported(capability = Capability.TrendingPosts)),
                timelines.timeline(TimelineKind.Trending, null),
            )
            assertTrue(mock.requests.isEmpty())
        }
}
