package zone.thewired.droid.core.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseVersionTest {
    @Test
    fun `parses a tag with a v`() {
        assertEquals(ReleaseVersion(name = "1.0.0", code = 1_000_000), releaseVersionOf("v1.0.0"))
    }

    @Test
    fun `parses a tag without a v`() {
        assertEquals(ReleaseVersion(name = "1.2.3", code = 1_002_003), releaseVersionOf("1.2.3"))
    }

    @Test
    fun `gives each part its place`() {
        assertEquals(10_020_030, releaseVersionOf("v10.20.30")?.code)
    }

    @Test
    fun `rejects anything that is not three small numbers`() {
        listOf("v1.2", "v1.2.3.4", "v1.2.3-rc1", "v1.1000.0", "vx.y.z", "").forEach { tag ->
            assertNull(releaseVersionOf(tag), "tag '$tag'")
        }
    }
}
