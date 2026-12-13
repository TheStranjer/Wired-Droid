package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminFrontendsTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminFrontends.frontends())
            assertEquals(UNSUPPORTED, UnsupportedAdminFrontends.install("admin-fe", null))
            assertEquals(UNSUPPORTED, UnsupportedAdminFrontends.makePrimary("admin-fe", "stable"))
        }
}
