package zone.thewired.droid.core.logging

import kotlin.time.Clock

/**
 * A bounded, thread-safe, in-memory log that redacts secrets on the way in and
 * drops the oldest entry once [capacity] is exceeded. Entries below
 * [minimumLevel] are not kept: release builds keep [LogLevel.Info] and up, so
 * the step-by-step [LogLevel.Debug] trace exists only in debug builds and tests.
 */
public class LogBuffer(
    private val capacity: Int,
    private val clock: Clock,
    private val minimumLevel: LogLevel = LogLevel.Debug,
) : LogSink {
    private val lock = Any()
    private val buffer = ArrayDeque<LogEntry>()

    init {
        require(capacity > 0) { "capacity must be positive: $capacity" }
    }

    /** A snapshot of the entries, oldest first. */
    public val entries: List<LogEntry>
        get() = synchronized(lock) { buffer.toList() }

    override fun log(
        level: LogLevel,
        tag: String,
        message: String,
    ) {
        if (level < minimumLevel) return
        val entry =
            LogEntry(
                time = clock.now(),
                level = level,
                tag = Redaction.redact(tag),
                message = Redaction.redact(message),
            )
        synchronized(lock) {
            buffer.addLast(entry)
            if (buffer.size > capacity) buffer.removeFirst()
        }
    }

    /** Returns [header], a blank line, then one `<time> <LEVEL> <tag>: <message>` line per entry. */
    public fun export(header: String): String {
        val lines = entries.map { "${it.time} ${it.level.name.uppercase()} ${it.tag}: ${it.message}" }
        return (listOf(header, "") + lines).joinToString(separator = "\n")
    }
}
