package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Relationship
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.api.entity.StatusEntity
import zone.thewired.droid.protocol.activitypub.mapping.SAMPLE_HOST
import zone.thewired.droid.protocol.activitypub.mapping.toPost
import zone.thewired.droid.protocol.activitypub.mapping.toProfile
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivityPubProfilesTest {
    private val accountId = "109301234567890456"
    private val accountPath = "/api/v1/accounts/$accountId"
    private val following =
        Relationship(
            accountId = accountId,
            isFollowing = true,
            isFollowedBy = true,
            isRequested = false,
            isBlocking = false,
            isMuting = false,
        )

    private fun profiles(vararg answers: Pair<String, MockAnswer>): Pair<MockApi, ActivityPubProfiles> {
        val mock = MockApi(answers.toMap())
        return mock to ActivityPubProfiles(api = mock.client, account = mock.account)
    }

    @Test
    fun `profile reads the account and maps it`() =
        runTest {
            val body = Fixtures.read("api/account.json")
            val (mock, profiles) = profiles(accountPath to MockAnswer(body = body))
            val expected = ApiJson.decodeFromString<AccountEntity>(body).toProfile(SAMPLE_HOST)
            assertEquals(Outcome.Success(expected), profiles.profile(accountId))
            assertEquals(HttpMethod.Get, mock.requests.single().method)
        }

    @Test
    fun `profile passes a failure through`() =
        runTest {
            val (_, profiles) = profiles(accountPath to MockAnswer(body = "", status = HttpStatusCode.NotFound))
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.profile(accountId))
        }

    @Test
    fun `posts reads the statuses with a page size, a cursor and the link header`() =
        runTest {
            val body = Fixtures.read("api/timeline-home.json")
            val link =
                """<https://example.social$accountPath/statuses?max_id=100>; rel="next", """ +
                    """<https://example.social$accountPath/statuses?min_id=200>; rel="prev""""
            val (mock, profiles) = profiles("$accountPath/statuses" to MockAnswer(body = body, link = link))
            val expected = ApiJson.decodeFromString<List<StatusEntity>>(body).map { it.toPost(SAMPLE_HOST) }
            assertEquals(
                Outcome.Success(Page(items = expected, next = Cursor("max_id=100"), previous = Cursor("min_id=200"))),
                profiles.posts(accountId, Cursor("max_id=50")),
            )
            val parameters = mock.parameters()
            assertEquals("20", parameters["limit"])
            assertEquals("50", parameters["max_id"])
        }

    @Test
    fun `posts without a cursor sends only the page size`() =
        runTest {
            val (mock, profiles) = profiles("$accountPath/statuses" to MockAnswer(body = "[]"))
            assertEquals(Outcome.Success(Page(emptyList(), null, null)), profiles.posts(accountId, cursor = null))
            assertEquals(setOf("limit"), mock.parameters().names())
        }

    @Test
    fun `posts passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Unauthorized)
            val (_, profiles) = profiles("$accountPath/statuses" to failing)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), profiles.posts(accountId, cursor = null))
        }

    @Test
    fun `relationship maps the first element of the list`() =
        runTest {
            val (mock, profiles) =
                profiles("/api/v1/accounts/relationships" to MockAnswer(body = Fixtures.read("api/relationships.json")))
            assertEquals(Outcome.Success(following), profiles.relationship(accountId))
            assertEquals(accountId, mock.parameters()["id[]"])
        }

    @Test
    fun `relationship fails with not found on an empty list`() =
        runTest {
            val (_, profiles) = profiles("/api/v1/accounts/relationships" to MockAnswer(body = "[]"))
            assertEquals(Outcome.Failure(SessionError.NotFound), profiles.relationship(accountId))
        }

    @Test
    fun `relationship passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.TooManyRequests)
            val (_, profiles) = profiles("/api/v1/accounts/relationships" to failing)
            assertEquals(
                Outcome.Failure(SessionError.RateLimited(retryAfterSeconds = null)),
                profiles.relationship(accountId),
            )
        }

    @Test
    fun `setFollowing true posts to follow`() =
        runTest {
            val body = """{"id":"$accountId","following":true,"followed_by":true}"""
            val (mock, profiles) = profiles("$accountPath/follow" to MockAnswer(body = body))
            assertEquals(Outcome.Success(following), profiles.setFollowing(accountId, follow = true))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals("$accountPath/follow", request.url.encodedPath)
        }

    @Test
    fun `setFollowing false posts to unfollow`() =
        runTest {
            val body = """{"id":"$accountId","following":false,"followed_by":true}"""
            val (mock, profiles) = profiles("$accountPath/unfollow" to MockAnswer(body = body))
            assertEquals(
                Outcome.Success(following.copy(isFollowing = false)),
                profiles.setFollowing(accountId, follow = false),
            )
            assertEquals("$accountPath/unfollow", mock.path())
        }

    @Test
    fun `setFollowing passes a failure through`() =
        runTest {
            val failing = MockAnswer(body = "", status = HttpStatusCode.Forbidden)
            val (_, profiles) = profiles("$accountPath/follow" to failing)
            assertEquals(Outcome.Failure(SessionError.Unauthorized), profiles.setFollowing(accountId, follow = true))
        }
}
