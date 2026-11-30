package zone.thewired.droid.core.logging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class LogBufferTest {
    private class FakeClock(
        var current: Instant = Instant.parse("2026-01-02T03:04:05Z"),
    ) : Clock {
        override fun now(): Instant = current

        fun advance() {
            current += 1.seconds
        }
    }

    @Test
    fun `keeps entries in order with the clock time`() {
        val clock = FakeClock()
        val buffer = LogBuffer(capacity = 10, clock = clock)
        buffer.log(LogLevel.Info, "net", "first")
        clock.advance()
        buffer.log(LogLevel.Warn, "db", "second")

        assertEquals(
            listOf(
                LogEntry(
                    time = Instant.parse("2026-01-02T03:04:05Z"),
                    level = LogLevel.Info,
                    tag = "net",
                    message = "first",
                ),
                LogEntry(
                    time = Instant.parse("2026-01-02T03:04:06Z"),
                    level = LogLevel.Warn,
                    tag = "db",
                    message = "second",
                ),
            ),
            buffer.entries,
        )
    }

    @Test
    fun `drops the oldest entry at capacity`() {
        val buffer = LogBuffer(capacity = 2, clock = FakeClock())
        listOf("a", "b", "c").forEach { buffer.log(LogLevel.Debug, "t", it) }

        assertEquals(listOf("b", "c"), buffer.entries.map { it.message })
    }

    @Test
    fun `returns a snapshot that later logs do not change`() {
        val buffer = LogBuffer(capacity = 5, clock = FakeClock())
        buffer.log(LogLevel.Info, "t", "one")
        val snapshot = buffer.entries
        buffer.log(LogLevel.Info, "t", "two")

        assertEquals(1, snapshot.size)
        assertEquals(2, buffer.entries.size)
    }

    @Test
    fun `redacts secrets in the message and the tag`() {
        val buffer = LogBuffer(capacity = 5, clock = FakeClock())
        buffer.log(LogLevel.Error, "tag access_token=abc", "Authorization: Bearer abc")

        val entry = buffer.entries.single()
        assertEquals("tag access_token=[redacted]", entry.tag)
        assertEquals("Authorization: Bearer [redacted]", entry.message)
    }

    @Test
    fun `exports the header, a blank line and one line per entry`() {
        val clock = FakeClock()
        val buffer = LogBuffer(capacity = 10, clock = clock)
        buffer.log(LogLevel.Info, "net", "GET /home")
        clock.advance()
        buffer.log(LogLevel.Error, "auth", "token=1 password=hunter2")

        assertEquals(
            listOf(
                "Wired Droid 1.0",
                "",
                "2026-01-02T03:04:05Z INFO net: GET /home",
                "2026-01-02T03:04:06Z ERROR auth: token=1 password=[redacted]",
            ).joinToString(separator = "\n"),
            buffer.export("Wired Droid 1.0"),
        )
    }

    @Test
    fun `keeps every level by default`() {
        val buffer = LogBuffer(capacity = 10, clock = FakeClock())
        LogLevel.entries.forEach { buffer.log(it, "t", it.name) }

        assertEquals(LogLevel.entries, buffer.entries.map { it.level })
    }

    @Test
    fun `drops entries below the minimum level`() {
        val buffer = LogBuffer(capacity = 10, clock = FakeClock(), minimumLevel = LogLevel.Info)
        LogLevel.entries.forEach { buffer.log(it, "t", it.name) }

        assertEquals(listOf(LogLevel.Info, LogLevel.Warn, LogLevel.Error), buffer.entries.map { it.level })
    }

    @Test
    fun `exports only the header and a blank line when empty`() {
        assertEquals("head\n", LogBuffer(capacity = 1, clock = FakeClock()).export("head"))
    }

    @Test
    fun `rejects a capacity that is not positive`() {
        assertFailsWith<IllegalArgumentException> { LogBuffer(capacity = 0, clock = FakeClock()) }
        assertFailsWith<IllegalArgumentException> { LogBuffer(capacity = -1, clock = FakeClock()) }
    }

    @Test
    fun `keeps every entry written concurrently from several threads`() {
        val buffer = LogBuffer(capacity = 1000, clock = FakeClock())
        val threads =
            List(4) { thread ->
                Thread { repeat(100) { buffer.log(LogLevel.Info, "thread-$thread", "message $it") } }
            }
        threads.forEach { it.start() }
        threads.forEach { it.join() }

        assertEquals(400, buffer.entries.size)
    }
}
