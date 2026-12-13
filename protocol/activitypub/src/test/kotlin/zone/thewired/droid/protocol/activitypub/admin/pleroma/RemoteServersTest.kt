package zone.thewired.droid.protocol.activitypub.admin.pleroma

import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteServersTest {
    @Test
    fun `adds https to a host name`() {
        assertEquals("https://other.example", httpsAddress("other.example"))
    }

    @Test
    fun `turns http into https and drops the trailing slash`() {
        assertEquals("https://other.example", httpsAddress("http://other.example/"))
    }

    @Test
    fun `keeps an https address`() {
        assertEquals("https://other.example", httpsAddress(" https://other.example "))
    }
}
