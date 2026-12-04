package zone.thewired.droid.core.data.notifications

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.TestDoubles.MemoryDisplayedStore
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class DisplayedNotificationsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val now = Instant.fromEpochSeconds(1_700_000_000)
    private val key = SampleData.accountKey()
    private val store = MemoryDisplayedStore()
    private val displayed =
        DisplayedNotifications(
            store = store,
            clock =
                object : Clock {
                    override fun now(): Instant = now
                },
            log = diagnostics.log,
        )

    @Test
    fun `records ids with the current time`() =
        runTest {
            displayed.record(key, listOf("1", "2"))

            assertEquals(mapOf("1" to now, "2" to now), store.displayed(key.storageKey))
            assertEquals(setOf("1", "2"), displayed.displayed(key))
        }

    @Test
    fun `recording nothing writes nothing`() =
        runTest {
            displayed.record(key, emptyList())

            assertEquals(0, store.writes)
            assertEquals(emptySet(), displayed.displayed(key))
        }
}
