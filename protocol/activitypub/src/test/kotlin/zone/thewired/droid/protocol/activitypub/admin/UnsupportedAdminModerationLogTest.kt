package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminModerationLogTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminModerationLog.entries(null, null))
        }
}
