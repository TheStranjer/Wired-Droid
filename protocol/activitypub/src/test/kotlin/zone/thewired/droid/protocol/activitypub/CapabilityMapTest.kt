package zone.thewired.droid.protocol.activitypub

import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import kotlin.test.Test
import kotlin.test.assertTrue

class CapabilityMapTest {
    @Test
    fun `a server that names no post formats cannot take markdown`() {
        val capabilities =
            CapabilityMap.capabilitiesOf(family = BackendFamily.Pleroma, version = null, features = emptySet())
        assertTrue(!capabilities.has(Capability.MarkdownPosts))
    }
}
