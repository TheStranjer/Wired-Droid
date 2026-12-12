package zone.thewired.droid.protocol.activitypub

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ServerAddress
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.Detection
import zone.thewired.droid.core.protocol.ServerLimits
import zone.thewired.droid.core.protocol.ServerSoftware
import zone.thewired.droid.core.protocol.UnsupportedReason
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.without
import zone.thewired.droid.core.testing.Fixtures
import zone.thewired.droid.core.testing.mockHttpClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActivityPubAdapterTest {
    /**
     * Serves the recorded fixture [name] for the server [host], plus the instance fixture [instance]
     * at [instancePath].
     */
    private fun recorded(
        name: String,
        host: String,
        instance: String = "instance/mastodon-v2.json",
        instancePath: String = "/api/v2/instance",
    ): HttpClient {
        val links = Fixtures.read("nodeinfo/$name.links.json")
        val document = Fixtures.read("nodeinfo/$name.nodeinfo.json")
        val hrefs = Regex(""""href":\s*"([^"]+)"""").findAll(links).map { it.groupValues[1] }
        return mockHttpClient(
            mapOf("https://$host/.well-known/nodeinfo" to links) +
                hrefs.associateWith { document } +
                mapOf("https://$host$instancePath" to Fixtures.read(instance)),
        )
    }

    private suspend fun detect(
        http: HttpClient,
        host: String,
    ): Detection = ActivityPubAdapter(http).detect(ServerAddress(host))

    @Test
    fun `its id is activitypub`() {
        assertEquals("activitypub", ActivityPubAdapter(mockHttpClient(emptyMap())).id.value)
    }

    @Test
    fun `wired is supported with everything it advertises`() =
        runTest {
            val detection = assertIs<Detection.Supported>(detect(recorded("wired1", "wired1.test"), "wired1.test"))
            assertEquals(ServerSoftware("wired", "1.0.0 (compatible; Pleroma 2.10.2)"), detection.software)
            assertEquals(
                Capabilities(
                    setOf(
                        Capability.EmojiReactions,
                        Capability.CustomEmojiReactions,
                        Capability.QuotePosting,
                        Capability.Editing,
                        Capability.ChatMessages,
                        Capability.Polls,
                        Capability.Streaming,
                        Capability.GroupedNotifications,
                        Capability.LocalOnlyPosts,
                        Capability.SettingsStore,
                        Capability.ExplicitAddressing,
                        Capability.MarkdownPosts,
                        Capability.Scrobbles,
                        Capability.FilterGroups,
                        Capability.HomeMarker,
                        Capability.AdminReports,
                        Capability.AdminUsers,
                        Capability.AdminPosts,
                        Capability.AdminConfig,
                        Capability.AdminEmojiPacks,
                        Capability.AdminAnnouncements,
                        Capability.AdminFrontends,
                        Capability.AdminRelays,
                        Capability.AdminStats,
                        Capability.AdminModerationLog,
                    ),
                ),
                detection.capabilities,
            )
            assertEquals(MASTODON_V2_LIMITS, detection.limits)
        }

    @Test
    fun `akkoma speaks the pleroma dialect without listens`() =
        runTest {
            val pleromaHttp =
                recorded(name = "pleroma", host = "pleroma.test", instance = PLEROMA_V1, instancePath = V1_PATH)
            val akkomaHttp =
                recorded(name = "akkoma", host = "akkoma.test", instance = PLEROMA_V1, instancePath = V1_PATH)
            val pleroma = assertIs<Detection.Supported>(detect(pleromaHttp, "pleroma.test"))
            val akkoma = assertIs<Detection.Supported>(detect(akkomaHttp, "akkoma.test"))
            assertTrue(pleroma.capabilities.has(Capability.ChatMessages))
            assertTrue(pleroma.capabilities.has(Capability.ExplicitAddressing))
            assertTrue(pleroma.capabilities.has(Capability.MarkdownPosts))
            assertTrue(pleroma.capabilities.has(Capability.Scrobbles))
            assertEquals(pleroma.capabilities.without(Capability.Scrobbles), akkoma.capabilities)
            assertEquals(pleroma.limits, akkoma.limits)
            assertEquals(5000, pleroma.limits.maxCharacters)
            assertEquals("akkoma", akkoma.software.name)
        }

    @Test
    fun `a supported server without an instance document gets the default limits`() =
        runTest {
            val http =
                mockHttpClient(
                    mapOf(
                        "https://odd.test/.well-known/nodeinfo" to LINKS_TO_ODD,
                        "https://odd.test/nodeinfo/2.0" to
                            """{"version":"2.0","software":{"name":"Mastodon","version":"4.3.0"}}""",
                    ),
                )
            val detection = assertIs<Detection.Supported>(detect(http, "odd.test"))
            assertEquals(ServerLimits.DEFAULT, detection.limits)
        }

    @Test
    fun `a current mastodon gets its capabilities from its version`() =
        runTest {
            val detection =
                assertIs<Detection.Supported>(detect(recorded("mastodon", "mastodon.test"), "mastodon.test"))
            assertTrue(detection.capabilities.has(Capability.QuotePosting))
            assertTrue(detection.capabilities.has(Capability.GroupedNotifications))
            assertTrue(!detection.capabilities.has(Capability.ChatMessages))
            assertTrue(!detection.capabilities.has(Capability.ExplicitAddressing))
            assertTrue(!detection.capabilities.has(Capability.MarkdownPosts))
            assertTrue(!detection.capabilities.has(Capability.Scrobbles))
        }

    @Test
    fun `a mastodon older than the minimum is refused`() =
        runTest {
            val detection = detect(recorded("mastodon-old", "mastodon-old.test"), "mastodon-old.test")
            val reason = assertIs<UnsupportedReason.SoftwareTooOld>(assertIs<Detection.Unsupported>(detection).reason)
            assertEquals("4.2.0", reason.minimumVersion)
            assertEquals("4.1.0", reason.software.version)
        }

    @Test
    fun `software outside the supported families is refused`() =
        runTest {
            val detection = assertIs<Detection.Unsupported>(detect(recorded("misskey", "misskey.test"), "misskey.test"))
            assertEquals("misskey", assertIs<UnsupportedReason.UnknownSoftware>(detection.reason).software.name)
        }

    @Test
    fun `a version string that cannot be read counts as current`() =
        runTest {
            val http =
                mockHttpClient(
                    mapOf(
                        "https://odd.test/.well-known/nodeinfo" to LINKS_TO_ODD,
                        "https://odd.test/nodeinfo/2.0" to
                            """{"version":"2.0","software":{"name":"Mastodon","version":"nightly"}}""",
                    ),
                )
            val detection = assertIs<Detection.Supported>(detect(http, "odd.test"))
            assertTrue(detection.capabilities.has(Capability.QuotePosting))
        }

    @Test
    fun `a missing discovery document makes the server unreachable`() =
        runTest {
            val reason = unreachable(detect(mockHttpClient(emptyMap()), "gone.test"))
            assertEquals("HTTP 404 from https://gone.test/.well-known/nodeinfo", reason.detail)
        }

    @Test
    fun `a discovery document without a 2_x link makes the server unreachable`() =
        runTest {
            val http =
                mockHttpClient(
                    mapOf(
                        "https://old.test/.well-known/nodeinfo" to LINKS_TO_1_0_ONLY,
                    ),
                )
            assertEquals("no NodeInfo 2.x link at https://old.test", unreachable(detect(http, "old.test")).detail)
        }

    @Test
    fun `unreadable json makes the server unreachable`() =
        runTest {
            val http = mockHttpClient(mapOf("https://junk.test/.well-known/nodeinfo" to "<html>"))
            assertTrue(unreachable(detect(http, "junk.test")).detail.startsWith("unreadable NodeInfo"))
        }

    @Test
    fun `a network failure makes the server unreachable`() =
        runTest {
            val http = HttpClient(MockEngine { throw IOException("connection refused") })
            assertEquals("network error: connection refused", unreachable(detect(http, "down.test")).detail)
        }

    @Test
    fun `its sign-in registers the app on the server`() =
        runTest {
            val apps = """{"client_id":"cid","client_secret":"csecret"}"""
            val adapter = ActivityPubAdapter(mockPostClient(apps))
            val outcome = adapter.signIn.start(ServerAddress("x.test"), "https://app.test/callback")
            val start = (outcome as Outcome.Success).value
            assertTrue(start.authorizeUrl.startsWith("https://x.test/oauth/authorize?"))
            assertEquals(adapter.id, start.state.protocol)
        }

    @Test
    fun `it opens a session for the account with the given capabilities`() {
        val account = AccountKey(ActivityPub.ID, ServerAddress("x.test"), "7")
        val capabilities = Capabilities(setOf(Capability.Polls))
        val session = ActivityPubAdapter(mockHttpClient(emptyMap())).openSession(account, "token", capabilities)
        assertEquals(account, session.account)
        assertEquals(capabilities, session.capabilities)
    }

    @Test
    fun `its sessions report refused credentials for their account`() =
        runTest {
            val account = AccountKey(ActivityPub.ID, ServerAddress("x.test"), "7")
            val http = HttpClient(MockEngine { respond(content = "", status = HttpStatusCode.Unauthorized) })
            val reported = mutableListOf<AccountKey>()
            val adapter = ActivityPubAdapter(http, unauthorized = { reported += it })
            val session = adapter.openSession(account, "token", Capabilities(emptySet()))
            assertEquals(Outcome.Failure(SessionError.Unauthorized), session.notifications.unreadCount())
            assertEquals(listOf(account), reported)
        }

    private fun mockPostClient(body: String): HttpClient =
        HttpClient(
            MockEngine {
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            },
        )

    private fun unreachable(detection: Detection): UnsupportedReason.Unreachable =
        assertIs<UnsupportedReason.Unreachable>(assertIs<Detection.Unsupported>(detection).reason)

    private companion object {
        const val PLEROMA_V1 = "instance/pleroma-v1.json"
        const val V1_PATH = "/api/v1/instance"
        val MASTODON_V2_LIMITS =
            ServerLimits(
                maxCharacters = 1000,
                maxMediaAttachments = 6,
                maxPollOptions = 8,
                maxPollOptionCharacters = 80,
                minPollExpirationSeconds = 600,
                maxPollExpirationSeconds = 604_800,
            )
        const val LINKS_TO_1_0_ONLY =
            """{"links":[{"rel":"http://nodeinfo.diaspora.software/ns/schema/1.0","href":"https://old.test/1"}]}"""
        const val LINKS_TO_ODD =
            """{"links":[{"rel":"http://nodeinfo.diaspora.software/ns/schema/2.0","href":"https://odd.test/nodeinfo/2.0"}]}"""
    }
}
