package zone.thewired.droid.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FixturesTest {
    @Test
    fun `reads a resource as text`() {
        assertEquals("""{"ok":true}""", Fixtures.read("sample/answer.json").trim())
    }

    @Test
    fun `fails loudly on a missing fixture`() {
        val error = assertFailsWith<IllegalStateException> { Fixtures.read("sample/missing.json") }
        assertEquals("No fixture at 'sample/missing.json'", error.message)
    }
}
