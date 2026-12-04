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

    private fun hasFilterGroups(family: BackendFamily): Boolean =
        CapabilityMap
            .capabilitiesOf(family = family, version = null, features = emptySet())
            .has(Capability.FilterGroups)
}
