package zone.thewired.droid.protocol.activitypub

import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CapabilityMapTest {
    private val sourceFeatures = setOf("wired:scrobble_source")

    private val pleromaAdmin =
        listOf(
            Capability.AdminReports,
            Capability.AdminUsers,
            Capability.AdminPosts,
            Capability.AdminConfig,
            Capability.AdminEmojiPacks,
            Capability.AdminAnnouncements,
            Capability.AdminRelays,
            Capability.AdminStats,
            Capability.AdminModerationLog,
        )

    @Test
    fun `a server that names no post formats cannot take markdown`() {
        val capabilities =
            CapabilityMap.capabilitiesOf(family = BackendFamily.Pleroma, version = null, features = emptySet())
        assertTrue(!capabilities.has(Capability.MarkdownPosts))
    }

    @Test
    fun `mastodon always has filter groups`() {
        assertTrue(hasFilterGroups(BackendFamily.Mastodon))
    }

    @Test
    fun `wired has filter groups`() {
        assertTrue(hasFilterGroups(BackendFamily.Wired))
    }

    @Test
    fun `pleroma and akkoma do not have filter groups`() {
        assertFalse(hasFilterGroups(BackendFamily.Pleroma))
        assertFalse(hasFilterGroups(BackendFamily.Akkoma))
    }

    @Test
    fun `wired and mastodon keep a home marker`() {
        assertTrue(has(BackendFamily.Wired, Capability.HomeMarker))
        assertTrue(has(BackendFamily.Mastodon, Capability.HomeMarker))
    }

    @Test
    fun `pleroma and akkoma do not keep a home marker`() {
        assertFalse(has(BackendFamily.Pleroma, Capability.HomeMarker))
        assertFalse(has(BackendFamily.Akkoma, Capability.HomeMarker))
    }

    @Test
    fun `wired and pleroma keep listens`() {
        assertTrue(has(BackendFamily.Wired, Capability.Scrobbles))
        assertTrue(has(BackendFamily.Pleroma, Capability.Scrobbles))
    }

    @Test
    fun `akkoma and mastodon do not keep listens`() {
        assertFalse(has(BackendFamily.Akkoma, Capability.Scrobbles))
        assertFalse(has(BackendFamily.Mastodon, Capability.Scrobbles))
    }

    @Test
    fun `wired keeps a listen's source app only when it advertises it`() {
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.ScrobbleSource, features = sourceFeatures))
        assertFalse(has(family = BackendFamily.Wired, capability = Capability.ScrobbleSource))
    }

    @Test
    fun `pleroma does not keep a listen's source app`() {
        assertFalse(has(family = BackendFamily.Pleroma, capability = Capability.ScrobbleSource))
    }

    @Test
    fun `every pleroma-dialect family has the admin capabilities`() {
        val families = listOf(BackendFamily.Wired, BackendFamily.Pleroma, BackendFamily.Akkoma)
        families.forEach { family ->
            pleromaAdmin.forEach { assertTrue(has(family, it), "$family lacks $it") }
            assertFalse(has(family, Capability.AdminPeerCrawl))
        }
    }

    @Test
    fun `pleroma and akkoma manage frontends`() {
        assertTrue(has(BackendFamily.Pleroma, Capability.AdminFrontends))
        assertTrue(has(BackendFamily.Akkoma, Capability.AdminFrontends))
    }

    @Test
    fun `wired manages no frontends`() {
        assertFalse(has(BackendFamily.Wired, Capability.AdminFrontends))
    }

    @Test
    fun `wired tunes its peer crawl only when it advertises it`() {
        val features = setOf("wired:peer_crawl")
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.AdminPeerCrawl, features = features))
    }

    @Test
    fun `mastodon has the report, account and stats admin capabilities`() {
        assertTrue(has(BackendFamily.Mastodon, Capability.AdminReports))
        assertTrue(has(BackendFamily.Mastodon, Capability.AdminUsers))
        assertTrue(has(BackendFamily.Mastodon, Capability.AdminStats))
        assertFalse(has(BackendFamily.Mastodon, Capability.AdminPosts))
        assertFalse(has(BackendFamily.Mastodon, Capability.AdminConfig))
        assertFalse(has(BackendFamily.Mastodon, Capability.AdminModerationLog))
    }

    @Test
    fun `the Connected timeline alone brings no trending posts`() {
        val features = setOf("wired:connected_timeline")
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.ConnectedTimeline, features = features))
        assertFalse(has(family = BackendFamily.Wired, capability = Capability.TrendingPosts, features = features))
    }

    @Test
    fun `a Wired server that advertises trends has trending posts`() {
        val features = setOf("wired:trends")
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.TrendingPosts, features = features))
    }

    @Test
    fun `a Wired server that advertises remote emoji lists them`() {
        val features = setOf("wired:remote_emojis")
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.RemoteEmojis, features = features))
        assertFalse(has(BackendFamily.Wired, Capability.RemoteEmojis))
    }

    @Test
    fun `a Wired server that advertises the Connected settings has the Connected admin`() {
        val features = setOf("wired:connected_settings")
        assertTrue(has(family = BackendFamily.Wired, capability = Capability.AdminConnected, features = features))
        assertFalse(has(BackendFamily.Wired, Capability.AdminConnected))
    }

    @Test
    fun `a Wired server without the Connected timeline has neither`() {
        assertFalse(has(BackendFamily.Wired, Capability.ConnectedTimeline))
        assertFalse(has(BackendFamily.Wired, Capability.TrendingPosts))
    }

    @Test
    fun `Pleroma and Akkoma have no trending posts`() {
        assertFalse(has(BackendFamily.Pleroma, Capability.TrendingPosts))
        assertFalse(has(BackendFamily.Akkoma, Capability.TrendingPosts))
    }

    @Test
    fun `every supported Mastodon has trending posts but no Connected timeline`() {
        val capabilities =
            CapabilityMap.capabilitiesOf(BackendFamily.Mastodon, SoftwareVersion(4, 2, 0), emptySet())
        assertTrue(capabilities.has(Capability.TrendingPosts))
        assertFalse(capabilities.has(Capability.ConnectedTimeline))
    }

    private fun hasFilterGroups(family: BackendFamily): Boolean = has(family, Capability.FilterGroups)

    private fun has(
        family: BackendFamily,
        capability: Capability,
        features: Set<String> = emptySet(),
    ): Boolean =
        CapabilityMap
            .capabilitiesOf(family = family, version = null, features = features)
            .has(capability)
}
