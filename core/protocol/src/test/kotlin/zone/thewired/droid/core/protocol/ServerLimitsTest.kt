package zone.thewired.droid.core.protocol

import kotlin.test.Test
import kotlin.test.assertEquals

class ServerLimitsTest {
    @Test
    fun `the default is the classic limits`() {
        val limits = ServerLimits.DEFAULT
        assertEquals(500, limits.maxCharacters)
        assertEquals(4, limits.maxMediaAttachments)
        assertEquals(4, limits.maxPollOptions)
        assertEquals(50, limits.maxPollOptionCharacters)
        assertEquals(300, limits.minPollExpirationSeconds)
        assertEquals(2_629_746, limits.maxPollExpirationSeconds)
    }
}
