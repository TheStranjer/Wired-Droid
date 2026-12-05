package zone.thewired.droid.protocol.activitypub

import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CapabilityMapTest {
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

    private fun hasFilterGroups(family: BackendFamily): Boolean = has(family, Capability.FilterGroups)

    private fun has(
        family: BackendFamily,
        capability: Capability,
    ): Boolean =
        CapabilityMap
            .capabilitiesOf(family = family, version = null, features = emptySet())
            .has(capability)
}
