package zone.thewired.droid.core.protocol.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutcomeTest {
    @Test
    fun `map transforms the value of a success`() {
        val outcome: Outcome<Int> = Outcome.Success(2)

        assertEquals(Outcome.Success("22"), outcome.map { "$it$it" })
    }

    @Test
    fun `map keeps a failure as it is`() {
        val outcome: Outcome<Int> = Outcome.Failure(SessionError.NotFound)

        assertEquals(Outcome.Failure(SessionError.NotFound), outcome.map { it + 1 })
    }

    @Test
    fun `valueOrNull returns the value of a success`() {
        assertEquals("ok", Outcome.Success("ok").valueOrNull())
    }

    @Test
    fun `valueOrNull returns null for a failure`() {
        val outcome: Outcome<String> = Outcome.Failure(SessionError.Unauthorized)

        assertNull(outcome.valueOrNull())
    }
}
