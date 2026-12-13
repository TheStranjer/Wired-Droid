package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminConfigTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.config())
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.descriptions())
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.save(emptyMap()))
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.reset(emptySet()))
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.needsReboot())
            assertEquals(UNSUPPORTED, UnsupportedAdminConfig.restart())
        }
}
