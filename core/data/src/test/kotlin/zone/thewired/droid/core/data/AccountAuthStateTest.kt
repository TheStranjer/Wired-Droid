package zone.thewired.droid.core.data

import org.junit.Rule
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals

class AccountAuthStateTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val first = TestDoubles.account("1").key
    private val second = TestDoubles.account("2").key

    @Test
    fun `starts with no account flagged`() {
        assertEquals(emptySet(), AccountAuthState(diagnostics.log).needsSignIn.value)
    }

    @Test
    fun `a refusal flags the account once`() {
        val lines = mutableListOf<String>()
        val state = AccountAuthState(LogSink { _, _, message -> lines += message })

        state.onUnauthorized(first)
        state.onUnauthorized(first)

        assertEquals(setOf(first), state.needsSignIn.value)
        assertEquals(listOf("needs sign-in: https://example.social"), lines)
    }

    @Test
    fun `clearing removes only that account`() {
        val state = AccountAuthState(diagnostics.log)
        state.onUnauthorized(first)
        state.onUnauthorized(second)

        state.clear(first)

        assertEquals(setOf(second), state.needsSignIn.value)
    }

    @Test
    fun `clearing an account that is not flagged changes nothing`() {
        val lines = mutableListOf<String>()
        val state = AccountAuthState(LogSink { _, _, message -> lines += message })
        state.onUnauthorized(second)
        lines.clear()

        state.clear(first)

        assertEquals(setOf(second), state.needsSignIn.value)
        assertEquals(emptyList(), lines)
    }
}
