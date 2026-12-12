package zone.thewired.droid.protocol.activitypub.admin.pleroma

import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import zone.thewired.droid.core.protocol.admin.AdminPolicy
import zone.thewired.droid.core.protocol.admin.AdminUser
import zone.thewired.droid.core.protocol.admin.AdminUserAction
import zone.thewired.droid.core.protocol.admin.AdminUserDetail
import zone.thewired.droid.core.protocol.admin.AdminUserOrigin
import zone.thewired.droid.core.protocol.admin.AdminUserQuery
import zone.thewired.droid.core.protocol.admin.AdminUserRole
import zone.thewired.droid.core.protocol.admin.AdminUserStatus
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.map
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.protocol.activitypub.api.ApiJson
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockAnswer
import zone.thewired.droid.protocol.activitypub.session.MockServer.MockApi
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The path of the accounts on the server. */
private const val USERS = "/api/v1/pleroma/admin/users"

/** The body naming `newbie` in a list. */
private const val NICKNAMES = """{"nicknames":["newbie"]}"""

/** The body naming `newbie` alone. */
private const val ONE_NICKNAME = """{"nickname":"newbie"}"""

/** The body that puts on, or takes off, the media-stripping policy of `newbie`. */
private const val TAGGED = """{"nicknames":["newbie"],"tags":["mrf_tag:media-strip"]}"""

/** The method and path each action that keeps the account must send. */
private val WRITES =
    mapOf(
        AdminUserAction.Activate to "PATCH $USERS/activate",
        AdminUserAction.Deactivate to "PATCH $USERS/deactivate",
        AdminUserAction.Approve to "PATCH $USERS/approve",
        AdminUserAction.ConfirmEmail to "PATCH $USERS/confirm_email",
        AdminUserAction.ResendConfirmation to "PATCH $USERS/resend_confirmation_email",
        AdminUserAction.Suggest to "PATCH $USERS/suggest",
        AdminUserAction.Unsuggest to "PATCH $USERS/unsuggest",
        AdminUserAction.ForcePasswordReset to "PATCH $USERS/force_password_reset",
        AdminUserAction.DisableMfa to "PUT $USERS/disable_mfa",
        AdminUserAction.GrantModerator to "POST $USERS/permission_group/moderator",
        AdminUserAction.RevokeModerator to "DELETE $USERS/permission_group/moderator",
        AdminUserAction.GrantAdmin to "POST $USERS/permission_group/admin",
        AdminUserAction.RevokeAdmin to "DELETE $USERS/permission_group/admin",
    )

class PleromaAdminUsersTest {
    /** A server holding one page of accounts and the account 7. */
    private val mock =
        MockApi(
            mapOf(
                USERS to MockAnswer(Fixtures.read("api/admin/users-pleroma.json")),
                "$USERS/7" to MockAnswer(Fixtures.read("api/admin/user-pleroma.json")),
            ),
        )

    /** The accounts of the server. */
    private val users = PleromaAdminUsers(api = mock.client, localHost = "example.social")

    /** The page [query] lists from [cursor]. */
    private suspend fun list(
        query: AdminUserQuery = AdminUserQuery(),
        cursor: Cursor? = null,
    ): Page<AdminUser> = assertIs<Outcome.Success<Page<AdminUser>>>(users.users(query, cursor)).value

    @Test
    fun `lists accounts a page at a time`() =
        runTest {
            val page = list()

            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(USERS, mock.path())
            assertEquals("1", mock.parameters()["page"])
            assertEquals("20", mock.parameters()["page_size"])
            assertNull(mock.parameters()["query"])
            assertNull(mock.parameters()["filters"])
            assertEquals(listOf("ann", "spam@bad.example", "newbie"), page.items.map { it.nickname })
            assertEquals(Cursor("page=2"), page.next)
            assertNull(page.previous)
        }

    @Test
    fun `the last page has no next cursor`() =
        runTest {
            val page = list(cursor = Cursor("page=3"))

            assertEquals("3", mock.parameters()["page"])
            assertNull(page.next)
        }

    @Test
    fun `searches and filters`() =
        runTest {
            val page =
                list(
                    AdminUserQuery(
                        text = " ann ",
                        origin = AdminUserOrigin.Local,
                        status = AdminUserStatus.Pending,
                        role = AdminUserRole.Moderators,
                    ),
                )

            assertEquals("ann", mock.parameters()["query"])
            assertEquals("local,need_approval,is_moderator", mock.parameters()["filters"])
            assertEquals(3, page.items.size)
        }

    @Test
    fun `a page says how many accounts it holds at most`() =
        runTest {
            val size = mock.client.get<PleromaAdminUserPageEntity>(path = USERS).map { it.body.pageSize }

            assertEquals(Outcome.Success(20L), size)
        }

    @Test
    fun `every filter has its pleroma name`() {
        val remote =
            AdminUserQuery(
                origin = AdminUserOrigin.Remote,
                status = AdminUserStatus.Active,
                role = AdminUserRole.Admins,
            )
        val deactivated = AdminUserQuery(status = AdminUserStatus.Deactivated)

        assertEquals(listOf("external", "active", "is_admin"), remote.pleromaFilters())
        assertEquals(listOf("deactivated"), deactivated.pleromaFilters())
    }

    @Test
    fun `opens an account with its actions`() =
        runTest {
            val detail = assertIs<Outcome.Success<AdminUserDetail>>(users.user("7")).value

            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals("$USERS/7", mock.path())
            assertEquals("newbie", detail.user.nickname)
            assertEquals("i like the wired", detail.user.registrationReason)
            assertEquals(
                listOf(
                    AdminUserAction.Deactivate,
                    AdminUserAction.ConfirmEmail,
                    AdminUserAction.ResendConfirmation,
                    AdminUserAction.Approve,
                    AdminUserAction.Suggest,
                    AdminUserAction.ForcePasswordReset,
                    AdminUserAction.DisableMfa,
                    AdminUserAction.GrantModerator,
                    AdminUserAction.GrantAdmin,
                    AdminUserAction.Delete,
                ),
                detail.actions,
            )
            assertEquals(AdminPolicy.entries, detail.policies)
        }

    /** A server that answers every write with [status], and shows an account when 7 or 9 is read again. */
    private fun writable(status: HttpStatusCode = HttpStatusCode.NoContent): MockApi {
        val paths = PLEROMA_USER_CALLS.values.map { "$USERS${it.path}" } + "$USERS/tag"
        val writes = paths.associateWith { MockAnswer(body = "", status = status) }
        val account = MockAnswer(Fixtures.read("api/admin/user-pleroma.json"))
        return MockApi(writes + listOf("$USERS/7", "$USERS/9").associateWith { account })
    }

    /** The accounts of the server [mock]. */
    private fun usersOf(mock: MockApi) = PleromaAdminUsers(api = mock.client, localHost = "example.social")

    /** The local sign-up of the fixtures. */
    private fun newbie(): AdminUser =
        ApiJson
            .decodeFromString<PleromaAdminAccountEntity>(Fixtures.read("api/admin/user-pleroma.json"))
            .toAdminUser("example.social")

    /** The remote account of the fixtures. */
    private fun spam(): AdminUser =
        ApiJson
            .decodeFromString<PleromaAdminUserPageEntity>(Fixtures.read("api/admin/users-pleroma.json"))
            .users
            .single { !it.isLocal }
            .toAdminUser("example.social")

    /** The method and path of this request. */
    private fun HttpRequestData.line(): String = "${method.value} ${url.encodedPath}"

    /** The JSON this request sent. */
    private fun HttpRequestData.json(): JsonElement = Json.parseToJsonElement(assertIs<TextContent>(body).text)

    @Test
    fun `each action sends its request and reads the account again`() =
        runTest {
            assertEquals(PLEROMA_USER_CALLS.keys - AdminUserAction.Delete, WRITES.keys)
            WRITES.forEach { (action, line) ->
                val mock = writable()

                val result = usersOf(mock).perform(newbie(), action)

                val detail = assertIs<Outcome.Success<AdminUserDetail?>>(result, action.name).value
                assertEquals("newbie", detail?.run { user.nickname }, action.name)
                val (write, reread) = mock.requests
                val body = if (action == AdminUserAction.DisableMfa) ONE_NICKNAME else NICKNAMES
                assertEquals(line, write.line(), action.name)
                assertEquals(Json.parseToJsonElement(body), write.json(), action.name)
                assertEquals("GET $USERS/7", reread.line(), action.name)
            }
        }

    @Test
    fun `deleting answers that the account is gone`() =
        runTest {
            val mock = writable()

            val result = usersOf(mock).perform(newbie(), AdminUserAction.Delete)

            assertEquals(Outcome.Success(null), result)
            assertEquals("DELETE $USERS", mock.requests.single().line())
            assertEquals(Json.parseToJsonElement(NICKNAMES), mock.requests.single().json())
        }

    @Test
    fun `mastodon-only actions are unsupported`() =
        runTest {
            val mock = writable()

            assertEquals(UNSUPPORTED, usersOf(mock).perform(newbie(), AdminUserAction.Suspend))
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `a refused action is not followed by a read`() =
        runTest {
            val mock = writable(status = HttpStatusCode.Forbidden)

            val result = usersOf(mock).perform(newbie(), AdminUserAction.Activate)

            assertEquals(Outcome.Failure(SessionError.Forbidden), result)
            assertEquals(1, mock.requests.size)
        }

    @Test
    fun `a policy is put on with its tag`() =
        runTest {
            val mock = writable()

            val result = usersOf(mock).setPolicy(newbie(), AdminPolicy.StripMedia, true)

            assertIs<Outcome.Success<AdminUserDetail>>(result)
            val (write, reread) = mock.requests
            assertEquals("PUT $USERS/tag", write.line())
            assertEquals(Json.parseToJsonElement(TAGGED), write.json())
            assertEquals("GET $USERS/7", reread.line())
        }

    @Test
    fun `a policy is taken off with its tag`() =
        runTest {
            val mock = writable()

            val result = usersOf(mock).setPolicy(newbie(), AdminPolicy.StripMedia, false)

            assertIs<Outcome.Success<AdminUserDetail>>(result)
            val (write, reread) = mock.requests
            assertEquals("DELETE $USERS/tag", write.line())
            assertEquals(Json.parseToJsonElement(TAGGED), write.json())
            assertEquals("GET $USERS/7", reread.line())
        }

    @Test
    fun `a remote account is named with its host`() =
        runTest {
            val mock = writable()

            val result = usersOf(mock).perform(spam(), AdminUserAction.Deactivate)

            assertIs<Outcome.Success<AdminUserDetail?>>(result)
            val expected = Json.parseToJsonElement("""{"nicknames":["spam@bad.example"]}""")
            val (write, reread) = mock.requests
            assertEquals(expected, write.json())
            assertEquals("GET $USERS/9", reread.line())
        }
}
