package zone.thewired.droid.protocol.activitypub.session

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.NotificationGroup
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
import kotlin.time.Instant

class ActivityPubGroupedNotificationsTest {
    private val grouping = Capabilities(setOf(Capability.GroupedNotifications))

    @Test
    fun `reads Mastodon groups with numeric ids`() =
        runTest {
            val link = """<https://example.social/api/v2/notifications?limit=30&max_id=40>; rel="next""""
            val server = serving(fixture("api/notifications-grouped-mastodon.json").copy(link = link))

            val page = page(over(server).groupedNotifications(null))

            assertEquals(3, page.items.size)
            val follows = page.items.first()
            assertEquals("follow-498862", follows.key)
            assertEquals(NotificationType.Follow, follows.type)
            assertEquals(3, follows.count)
            assertEquals("69", follows.newestId)
            assertEquals(listOf("follower3", "follower2", "follower1"), follows.accounts.map { it.handle.user })
            assertNull(follows.post)
            assertEquals(Instant.parse("2026-11-28T22:54:52.456Z"), follows.latestAt)
            assertEquals(
                "117675801383431127",
                page.items
                    .last()
                    .post
                    ?.id,
            )
            assertTrue(assertNotNull(page.next).value.contains("max_id=40"))
            val request = server.requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("https://example.social/api/v2/notifications?limit=20", request.url.toString())
        }

    @Test
    fun `reads Pleroma-dialect groups with a reaction`() =
        runTest {
            val groups = groups("api/notifications-grouped-pleroma.json")

            assertEquals("183", groups.first().newestId)
            assertEquals(
                listOf(NotificationType.Mention, NotificationType.PollEnded, NotificationType.Reaction),
                groups.map { it.type },
            )
            assertEquals("🔥", groups.last().reaction?.emoji)
        }

    @Test
    fun `reads Wired groups`() =
        runTest {
            val mention = groups("api/notifications-grouped-wired.json").first()

            assertEquals("01a2334a-0952-7728-88f4-e9bb504d8023", mention.newestId)
            assertEquals("01a2334a-08f7-738f-845f-0b8acc6d121d", mention.post?.id)
        }

    @Test
    fun `the three server families map to the same shape`() =
        runTest {
            val samples =
                listOf(
                    groups("api/notifications-grouped-mastodon.json").first { it.type == NotificationType.Boost },
                    groups("api/notifications-grouped-pleroma.json").first { it.type == NotificationType.Mention },
                    groups("api/notifications-grouped-wired.json").first { it.type == NotificationType.Mention },
                )

            samples.forEach { group ->
                assertEquals(1, group.accounts.size)
                assertNotNull(group.post)
                assertEquals(1, group.count)
                assertNull(group.reaction)
            }
        }

    @Test
    fun `an account or post missing from the envelope is left out`() =
        runTest {
            val body =
                """{"notification_groups":[{"group_key":"ungrouped-1","type":"mention",""" +
                    """"most_recent_notification_id":"1","sample_account_ids":["nobody"],"status_id":"gone"}]}"""
            val server = serving(MockServer.MockAnswer(body = body))

            val group = page(over(server).groupedNotifications(null)).items.single()

            assertTrue(group.accounts.isEmpty())
            assertNull(group.post)
            assertEquals(1, group.count)
        }

    @Test
    fun `fails as unsupported without the capability, without a request`() =
        runTest {
            val server = serving(fixture("api/notifications-grouped-mastodon.json"))

            val outcome = over(server, Capabilities.NONE).groupedNotifications(null)

            assertEquals(Outcome.Failure(SessionError.Unsupported(Capability.GroupedNotifications)), outcome)
            assertTrue(server.requests.isEmpty())
        }

    @Test
    fun `asks for some kinds by wire name, once each`() =
        runTest {
            val server = serving(fixture("api/notifications-grouped-pleroma.json"))

            val kinds = setOf(NotificationType.Mention, NotificationType.Reaction)
            val page = page(over(server).groupedNotifications(null, kinds))

            assertEquals(listOf("ungrouped-183", "ungrouped-178"), page.items.map { it.key })
            assertEquals(listOf("mention", "pleroma:emoji_reaction"), server.parameters().getAll("types[]"))
        }

    @Test
    fun `drops kinds the server sent although they were not asked for`() =
        runTest {
            val server = serving(fixture("api/notifications-grouped-pleroma.json"))

            val page = page(over(server).groupedNotifications(null, setOf(NotificationType.Mention)))

            assertEquals(listOf("ungrouped-183"), page.items.map { it.key })
        }

    @Test
    fun `a next page sends its kinds once`() =
        runTest {
            val server = serving(fixture("api/notifications-grouped-mastodon.json"))

            val cursor = Cursor("max_id=40&types[]=follow&types[]=reblog")
            val kinds = setOf(NotificationType.Follow, NotificationType.Boost)
            val page = page(over(server).groupedNotifications(cursor, kinds))

            assertEquals(3, page.items.size)
            assertEquals("40", server.parameters()["max_id"])
            assertEquals(listOf("follow", "reblog"), server.parameters().getAll("types[]"))
        }

    @Test
    fun `asking for no wire name sends no kinds`() =
        runTest {
            val server = serving(fixture("api/notifications-grouped-mastodon.json"))

            val page = page(over(server).groupedNotifications(null, setOf(NotificationType.Other)))

            assertTrue(page.items.isEmpty())
            assertNull(server.parameters().getAll("types[]"))
        }

    @Test
    fun `passes a server error through`() =
        runTest {
            val server = serving(MockServer.MockAnswer(body = "", status = HttpStatusCode.InternalServerError))

            val outcome = over(server).groupedNotifications(null)

            assertEquals(Outcome.Failure(SessionError.Server(500, "Internal Server Error")), outcome)
        }

    /** A server that answers the grouped list with [answer]. */
    private fun serving(answer: MockServer.MockAnswer) = MockServer.MockApi(mapOf(GROUPED_PATH to answer))

    /** Notifications over [server] with [capabilities]. */
    private fun over(
        server: MockServer.MockApi,
        capabilities: Capabilities = grouping,
    ) = ActivityPubNotifications(server.client, server.account, capabilities)

    /** A successful answer holding the fixture at [path]. */
    private fun fixture(path: String) = MockServer.MockAnswer(body = Fixtures.read(path))

    /** The page [outcome] holds; fails the test when it is not a success. */
    private fun page(outcome: Outcome<Page<NotificationGroup>>): Page<NotificationGroup> =
        assertIs<Outcome.Success<Page<NotificationGroup>>>(outcome).value

    /** The groups read from the fixture at [path]. */
    private suspend fun groups(path: String): List<NotificationGroup> =
        page(over(serving(fixture(path))).groupedNotifications(null)).items

    private companion object {
        const val GROUPED_PATH = "/api/v2/notifications"
    }
}
