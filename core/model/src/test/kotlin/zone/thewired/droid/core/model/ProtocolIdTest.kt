package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProtocolIdTest {
    @Test
    fun `keeps a well-formed id`() {
        assertEquals("activity-pub2", ProtocolId("activity-pub2").value)
    }

    @Test
    fun `prints as its value`() {
        assertEquals("matrix", ProtocolId("matrix").toString())
    }

    @Test
    fun `rejects uppercase, blanks and leading digits`() {
        listOf("ActivityPub", "", " ", "2fa", "a b").forEach { id ->
            assertFailsWith<IllegalArgumentException> { ProtocolId(id) }
        }
    }
}
