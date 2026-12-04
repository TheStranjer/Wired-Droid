package zone.thewired.droid.core.data.notifications

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.TestDoubles.MemoryDisplayedStore
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Notification
import zone.thewired.droid.core.model.NotificationType
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class DisplayedNotificationsTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val now = Instant.parse("2026-12-04T12:00:00Z")
    private val key = SampleData.accountKey()
    private val store = MemoryDisplayedStore()
    private val messages = mutableListOf<String>()
    private val displayed =
        DisplayedNotifications(
            store = store,
            clock =
                object : Clock {
                    override fun now(): Instant = now
                },
            log =
                LogSink { level, tag, message ->
                    messages += message
                    diagnostics.log.log(level, tag, message)
                },
        )

    /** Puts [ids] into the store as added [age] before now. */
    private suspend fun addedAgo(
        age: Duration,
        vararg ids: String,
    ) {
        store.add(key.storageKey, ids.toList(), now - age)
    }

    /** A mention with the server id [id] that the server says was seen or not. */
    private fun notification(
        id: String,
        isSeen: Boolean,
    ): Notification =
        Notification(
            id = id,
            type = NotificationType.Mention,
            createdAt = now,
            account = SampleData.author(),
            post = SampleData.post(),
            reaction = null,
            isSeen = isSeen,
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

    @Test
    fun `evicts notifications the server says were seen`() =
        runTest {
            addedAgo(1.hours, "5", "6")

            displayed.evict(key, listOf(notification("5", isSeen = true), notification("6", isSeen = false)), null)

            assertEquals(setOf("6"), displayed.displayed(key))
        }

    @Test
    fun `evicts notifications at or below the read marker`() =
        runTest {
            addedAgo(1.hours, "9", "10", "11")

            displayed.evict(key, emptyList(), "10")

            assertEquals(setOf("11"), displayed.displayed(key))
        }

    @Test
    fun `evicts fixed-width ids at or below the read marker`() =
        runTest {
            val read = "01a2334a-0952-7728-88f4-e9bb504d8023"
            val unread = "01a2334a-0952-7728-88f4-e9bb504d8024"
            addedAgo(1.hours, read, unread)

            displayed.evict(key, emptyList(), read)

            assertEquals(setOf(unread), displayed.displayed(key))
        }

    @Test
    fun `evicts notifications added a day ago or more`() =
        runTest {
            addedAgo(24.hours, "1")
            addedAgo(23.hours, "2")

            displayed.evict(key, emptyList(), null)

            assertEquals(setOf("2"), displayed.displayed(key))
        }

    @Test
    fun `keeps everything else and writes nothing`() =
        runTest {
            addedAgo(1.hours, "5", "6")
            val writes = store.writes

            displayed.evict(key, listOf(notification("5", isSeen = false)), "4")

            assertEquals(setOf("5", "6"), displayed.displayed(key))
            assertEquals(writes, store.writes)
        }

    @Test
    fun `an empty store reads nothing more`() =
        runTest {
            displayed.evict(key, listOf(notification("5", isSeen = true)), "5")

            assertEquals(0, store.writes)
            assertEquals(emptyList(), messages)
        }

    @Test
    fun `logs how many were evicted`() =
        runTest {
            addedAgo(1.hours, "5", "6")

            displayed.evict(key, emptyList(), "5")

            assertEquals(listOf("evicted 1 of 2 displayed"), messages)
        }
}
