package zone.thewired.droid.feature.autoscrobble

import org.junit.Rule
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the listener connection holds. */
class ListenerConnectionTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @Test
    fun `follows what the listener reports`() {
        val connection = ListenerConnection()
        assertFalse(connection.hasConnection.value)

        connection.markConnected()
        assertTrue(connection.hasConnection.value)

        connection.markDisconnected()
        assertFalse(connection.hasConnection.value)
    }
}
