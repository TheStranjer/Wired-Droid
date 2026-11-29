package zone.thewired.droid.core.protocol

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CapabilitiesTest {
    private val polls = Capabilities(setOf(Capability.Polls, Capability.Editing))

    @Test
    fun `has reports the features present`() {
        assertTrue(polls.has(Capability.Polls))
        assertFalse(polls.has(Capability.ChatMessages))
    }

    @Test
    fun `without drops one feature and keeps the rest`() {
        assertEquals(Capabilities(setOf(Capability.Editing)), polls.without(Capability.Polls))
        assertEquals(polls, polls.without(Capability.ChatMessages))
    }

    @Test
    fun `none has nothing`() {
        assertTrue(Capability.entries.none { Capabilities.NONE.has(it) })
    }
}
