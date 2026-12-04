package zone.thewired.droid.protocol.activitypub.session

import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineList
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.api.entity.AccountEntity
import zone.thewired.droid.protocol.activitypub.mapping.SAMPLE_HOST
import zone.thewired.droid.protocol.activitypub.mapping.toAuthor
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ActivityPubListsTest {
    private val listsPath = "/api/v1/lists"
    private val listPath = "/api/v1/lists/7"
    private val accountsPath = "/api/v1/lists/7/accounts"
    private val searchPath = "/api/v1/accounts/search"
    private val one = Fixtures.read("api/list-mastodon.json")
    private val accounts = Fixtures.read("api/list-accounts.json")
    private val authors: List<Author> =
        ApiJson.decodeFromString<List<AccountEntity>>(accounts).map { it.toAuthor(SAMPLE_HOST) }
    private val expectedLists = listOf(TimelineList("7", "friends"), TimelineList("8", "music"))

    private fun lists(
        path: String,
        answer: MockAnswer,
    ): Pair<MockApi, ActivityPubLists> {
        val mock = MockApi(mapOf(path to answer))
        return mock to ActivityPubLists(api = mock.client, account = mock.account)
    }

    private suspend fun listsFrom(fixture: String): List<TimelineList> {
        val (_, api) = lists(listsPath, MockAnswer(body = Fixtures.read(fixture)))
        return assertIs<Outcome.Success<List<TimelineList>>>(api.lists()).value
    }

    @Test
    fun `lists the reader's lists`() =
        runTest {
            val (mock, api) = lists(listsPath, MockAnswer(body = Fixtures.read("api/lists-mastodon.json")))
            assertEquals(Outcome.Success(expectedLists), api.lists())
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(listsPath, mock.path())
        }

    @Test
    fun `every server family lists lists in the same shape`() =
        runTest {
            assertEquals(expectedLists, listsFrom("api/lists-pleroma.json"))
            val wired = listsFrom("api/lists-wired.json")
            assertEquals(expectedLists.map { it.title }, wired.map { it.title })
            assertEquals("0190a0a0-0000-7000-8000-000000000007", wired.first().id)
        }

    @Test
    fun `creates a list`() =
        runTest {
            val (mock, api) = lists(listsPath, MockAnswer(body = one))
            assertEquals(Outcome.Success(TimelineList("7", "friends")), api.create("friends"))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(listsPath, mock.path())
            assertEquals(listOf("friends"), assertIs<FormDataContent>(request.body).formData.getAll("title"))
        }

    @Test
    fun `renames a list`() =
        runTest {
            val (mock, api) = lists(listPath, MockAnswer(body = one))
            assertEquals(Outcome.Success(TimelineList("7", "friends")), api.rename("7", "pals"))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals(listPath, mock.path())
            assertEquals("""{"title":"pals"}""", assertIs<TextContent>(request.body).text)
        }

    @Test
    fun `deletes a list`() =
        runTest {
            val (mock, api) = lists(listPath, MockAnswer(body = "{}"))
            assertEquals(Outcome.Success(Unit), api.delete("7"))
            assertEquals(HttpMethod.Delete, mock.requests.single().method)
            assertEquals(listPath, mock.path())
        }

    @Test
    fun `pages the members`() =
        runTest {
            val link = """<https://example.social$accountsPath?max_id=100>; rel="next""""
            val (mock, api) = lists(accountsPath, MockAnswer(body = accounts, link = link))
            val outcome = api.members("7", null)
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(accountsPath, mock.path())
            assertEquals("20", mock.parameters()["limit"])
            assertEquals(2, authors.size)
            assertEquals(
                Outcome.Success(Page(items = authors, next = Cursor("max_id=100"), previous = null)),
                outcome,
            )
        }

    @Test
    fun `adds a member`() =
        runTest {
            val (mock, api) = lists(accountsPath, MockAnswer(body = "{}"))
            assertEquals(Outcome.Success(Unit), api.addMember("7", "42"))
            val request = mock.requests.single()
            assertEquals(HttpMethod.Post, request.method)
            assertEquals(accountsPath, mock.path())
            assertEquals(listOf("42"), assertIs<FormDataContent>(request.body).formData.getAll("account_ids[]"))
        }

    @Test
    fun `removes a member`() =
        runTest {
            val (mock, api) = lists(accountsPath, MockAnswer(body = "{}"))
            assertEquals(Outcome.Success(Unit), api.removeMember("7", "42"))
            assertEquals(HttpMethod.Delete, mock.requests.single().method)
            assertEquals(accountsPath, mock.path())
            assertEquals(listOf("42"), mock.parameters().getAll("account_ids[]"))
        }

    @Test
    fun `searches followed accounts`() =
        runTest {
            val (mock, api) = lists(searchPath, MockAnswer(body = accounts))
            assertEquals(Outcome.Success(authors), api.followedAccounts("ada"))
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(searchPath, mock.path())
            assertEquals("ada", mock.parameters()["q"])
            assertEquals("true", mock.parameters()["following"])
            assertEquals("10", mock.parameters()["limit"])
        }

    @Test
    fun `passes failures through`() =
        runTest {
            val (_, api) = lists(listsPath, MockAnswer(body = "", status = HttpStatusCode.NotFound))
            assertEquals(Outcome.Failure(SessionError.NotFound), api.lists())
        }
}
