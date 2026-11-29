package zone.thewired.droid.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class HandleTest {
    @Test
    fun `parses with and without the leading at sign`() {
        val expected = Handle("lain", "wired.example")
        assertEquals(expected, Handle.parse("@lain@wired.example"))
        assertEquals(expected, Handle.parse("lain@Wired.Example"))
    }

    @Test
    fun `prints with the leading at sign`() {
        assertEquals("@lain@wired.example", Handle("lain", "wired.example").toString())
    }

    @Test
    fun `rejects malformed handles`() {
        listOf("lain", "@lain", "lain@", "a@b@c", "la in@wired.example", "lain@wired.example/x").forEach { input ->
            assertNull(Handle.parse(input), input)
        }
    }

    @Test
    fun `refuses invalid values in the constructor`() {
        assertFailsWith<IllegalArgumentException> { Handle("la in", "wired.example") }
        assertFailsWith<IllegalArgumentException> { Handle("lain", "Wired.Example") }
    }
}
