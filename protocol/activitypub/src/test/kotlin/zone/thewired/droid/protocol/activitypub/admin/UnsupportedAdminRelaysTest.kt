package zone.thewired.droid.protocol.activitypub.admin

import kotlinx.coroutines.test.runTest
import zone.thewired.droid.protocol.activitypub.session.UNSUPPORTED
import kotlin.test.Test
import kotlin.test.assertEquals

class UnsupportedAdminRelaysTest {
    @Test
    fun `every member answers unsupported`() =
        runTest {
            assertEquals(UNSUPPORTED, UnsupportedAdminRelays.relays())
            assertEquals(UNSUPPORTED, UnsupportedAdminRelays.follow("relay.example"))
            assertEquals(UNSUPPORTED, UnsupportedAdminRelays.unfollow("https://relay.example/actor", false))
        }
}
