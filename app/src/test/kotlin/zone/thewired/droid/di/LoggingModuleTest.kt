package zone.thewired.droid.di

import zone.thewired.droid.core.logging.LogLevel
import kotlin.test.Test
import kotlin.test.assertEquals

class LoggingModuleTest {
    @Test
    fun `provides a buffer that the sink writes to`() {
        val buffer = LoggingModule.logBuffer()
        LoggingModule.logSink(buffer).log(LogLevel.Info, "net", "hello")
        assertEquals(listOf("hello"), buffer.entries.map { it.message })
    }

    @Test
    fun `keeps the newest two thousand entries`() {
        val buffer = LoggingModule.logBuffer()
        repeat(2_001) { buffer.log(LogLevel.Debug, "t", "line $it") }
        assertEquals(2_000, buffer.entries.size)
        assertEquals("line 1", buffer.entries.first().message)
    }

    @Test
    fun `keeps the debug trace in a debug build`() {
        val buffer = LoggingModule.logBuffer()
        buffer.log(LogLevel.Debug, "timeline", "load requested")
        assertEquals(listOf("load requested"), buffer.entries.map { it.message })
    }

    @Test
    fun `redacts secrets on the way in`() {
        val buffer = LoggingModule.logBuffer()
        LoggingModule.logSink(buffer).log(LogLevel.Warn, "auth", "access_token=secret")
        assertEquals("access_token=[redacted]", buffer.entries.single().message)
    }
}
