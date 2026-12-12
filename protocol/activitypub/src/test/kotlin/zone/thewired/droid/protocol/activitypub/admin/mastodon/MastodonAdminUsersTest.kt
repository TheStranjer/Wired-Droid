package zone.thewired.droid.protocol.activitypub.admin.mastodon

import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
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

/** The path the accounts are listed at. */
private const val LIST = "/api/v2/admin/accounts"

/** The path of the account `ann`. */
private const val ANN = "/api/v1/admin/accounts/2"

class MastodonAdminUsersTest {
    /** The accounts of the server [mock]. */
    private fun usersOf(mock: MockApi) = MastodonAdminUsers(api = mock.client, localHost = "example.social")

    /** A server holding one page of accounts, with a link to the next. */
    private fun listing(): MockApi {
        val link = """<https://example.social$LIST?max_id=2>; rel="next""""
        return MockApi(mapOf(LIST to MockAnswer(body = Fixtures.read("api/admin/users-mastodon.json"), link = link)))
    }

    /** A server that answers `ann`, and every write to it with [status]. */
    private fun writable(status: HttpStatusCode = HttpStatusCode.OK): MockApi {
        val writes =
            MASTODON_USER_CALLS.values.mapNotNull { call ->
                when (call) {
                    is MastodonUserCall.Post -> "$ANN/${call.path}"
                    is MastodonUserCall.Action -> "$ANN/action"
                    MastodonUserCall.Remove -> null
                }
            }
        val account = MockAnswer(Fixtures.read("api/admin/user-mastodon.json"))
        return MockApi(writes.associateWith { MockAnswer(body = "{}", status = status) } + (ANN to account))
    }

    /** The local sign-up `ann`. */
    private fun ann(): AdminUser =
        ApiJson
            .decodeFromString<MastodonAdminAccountEntity>(Fixtures.read("api/admin/user-mastodon.json"))
            .toAdminUser("example.social")

    /** The limited remote account `spam`. */
    private fun spam(): AdminUser =
        ApiJson
            .decodeFromString<List<MastodonAdminAccountEntity>>(Fixtures.read("api/admin/users-mastodon.json"))
            .single { it.domain != null }
            .toAdminUser("example.social")

    /** The method and path of this request. */
    private fun HttpRequestData.line(): String = "${method.value} ${url.encodedPath}"

    /** The parameters [query] sends. */
    private suspend fun parametersOf(query: AdminUserQuery): Map<String, String?> {
        val mock = listing()
        assertIs<Outcome.Success<Page<AdminUser>>>(usersOf(mock).users(query, null))
        return mock.parameters().names().associateWith { mock.parameters()[it] }
    }

    @Test
    fun `lists accounts with link paging`() =
        runTest {
            val mock = listing()

            val result = usersOf(mock).users(AdminUserQuery(), null)

            val page = assertIs<Outcome.Success<Page<AdminUser>>>(result).value
            assertEquals(HttpMethod.Get, mock.requests.single().method)
            assertEquals(LIST, mock.path())
            assertEquals(setOf("limit"), mock.parameters().names())
            assertEquals("20", mock.parameters()["limit"])
            assertEquals(listOf("ann", "spam@bad.example"), page.items.map { it.nickname })
            assertEquals(Cursor("max_id=2"), page.next)
            assertNull(page.previous)
        }

    @Test
    fun `filters the way mastodon can`() =
        runTest {
            val local =
                AdminUserQuery(
                    text = " an ",
                    origin = AdminUserOrigin.Local,
                    status = AdminUserStatus.Deactivated,
                    role = AdminUserRole.Admins,
                )
            val remote =
                AdminUserQuery(
                    origin = AdminUserOrigin.Remote,
                    status = AdminUserStatus.Active,
                    role = AdminUserRole.Moderators,
                )

            assertEquals(
                mapOf(
                    "limit" to "20",
                    "origin" to "local",
                    "status" to "suspended",
                    "permissions" to "staff",
                    "username" to "an",
                ),
                parametersOf(local),
            )
            assertEquals(
                mapOf("limit" to "20", "origin" to "remote", "status" to "active", "permissions" to "staff"),
                parametersOf(remote),
            )
            assertEquals("pending", parametersOf(AdminUserQuery(status = AdminUserStatus.Pending))["status"])
        }

    @Test
    fun `opens an account with its actions`() =
        runTest {
            val mock = writable()

            val result = usersOf(mock).user("2")

            val detail = assertIs<Outcome.Success<AdminUserDetail>>(result).value
            assertEquals("GET $ANN", mock.requests.single().line())
            assertEquals("ann", detail.user.nickname)
            assertEquals(
                listOf(
                    AdminUserAction.Suspend,
                    AdminUserAction.Approve,
                    AdminUserAction.Reject,
                    AdminUserAction.Limit,
                    AdminUserAction.DisableLogin,
                    AdminUserAction.Sensitize,
                ),
                detail.actions,
            )
            assertTrue(detail.policies.isEmpty())
        }

    @Test
    fun `a silenced remote account can be unlimited`() {
        assertEquals(
            listOf(AdminUserAction.Suspend, AdminUserAction.Unlimit, AdminUserAction.Sensitize),
            mastodonActions(spam()),
        )
    }

    @Test
    fun `a suspended account can be unsuspended and deleted`() {
        val actions = mastodonActions(ann().copy(isActive = false))

        assertEquals(AdminUserAction.Unsuspend, actions.first())
        assertEquals(AdminUserAction.Delete, actions.last())
    }

    @Test
    fun `a locked and sensitized account can be restored`() {
        val actions = mastodonActions(ann().copy(isLoginDisabled = true, isSensitized = true))

        assertTrue(AdminUserAction.EnableLogin in actions)
        assertTrue(AdminUserAction.Unsensitize in actions)
    }

    @Test
    fun `actions with a path post to it and read the account again`() =
        runTest {
            val paths =
                mapOf(
                    AdminUserAction.Unsuspend to "unsuspend",
                    AdminUserAction.Approve to "approve",
                    AdminUserAction.Unlimit to "unsilence",
                    AdminUserAction.EnableLogin to "enable",
                    AdminUserAction.Unsensitize to "unsensitive",
                )

            paths.forEach { (action, path) ->
                val mock = writable()

                val result = usersOf(mock).perform(ann(), action)

                val detail = assertIs<Outcome.Success<AdminUserDetail?>>(result, action.name).value
                assertEquals("ann", detail?.run { user.nickname }, action.name)
                val (write, reread) = mock.requests
                assertEquals("POST $ANN/$path", write.line(), action.name)
                assertEquals("GET $ANN", reread.line(), action.name)
            }
        }

    @Test
    fun `moderation actions post their type`() =
        runTest {
            val types =
                mapOf(
                    AdminUserAction.Suspend to "suspend",
                    AdminUserAction.Limit to "silence",
                    AdminUserAction.DisableLogin to "disable",
                    AdminUserAction.Sensitize to "sensitive",
                )

            types.forEach { (action, type) ->
                val mock = writable()

                val result = usersOf(mock).perform(ann(), action)

                assertIs<Outcome.Success<AdminUserDetail?>>(result, action.name)
                val (write, reread) = mock.requests
                assertEquals("POST $ANN/action", write.line(), action.name)
                assertEquals(type, assertIs<FormDataContent>(write.body).formData["type"], action.name)
                assertEquals("GET $ANN", reread.line(), action.name)
            }
        }

    @Test
    fun `rejecting and deleting leave no account`() =
        runTest {
            val rejecting = writable()
            val deleting = writable()

            assertEquals(Outcome.Success(null), usersOf(rejecting).perform(ann(), AdminUserAction.Reject))
            assertEquals(Outcome.Success(null), usersOf(deleting).perform(ann(), AdminUserAction.Delete))

            assertEquals("POST $ANN/reject", rejecting.requests.single().line())
            assertEquals("DELETE $ANN", deleting.requests.single().line())
        }

    @Test
    fun `pleroma-only actions and policies are unsupported`() =
        runTest {
            val mock = writable()

            assertEquals(UNSUPPORTED, usersOf(mock).perform(ann(), AdminUserAction.Activate))
            assertEquals(UNSUPPORTED, usersOf(mock).setPolicy(ann(), AdminPolicy.StripMedia, true))
            assertTrue(mock.requests.isEmpty())
        }

    @Test
    fun `a refused action is not followed by a read`() =
        runTest {
            val mock = writable(status = HttpStatusCode.Forbidden)

            val result = usersOf(mock).perform(ann(), AdminUserAction.Unsuspend)

            assertEquals(Outcome.Failure(SessionError.Forbidden), result)
            assertEquals(1, mock.requests.size)
        }
}
