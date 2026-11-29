package zone.thewired.droid.core.logging

import kotlin.time.Clock

/**
 * A bounded, thread-safe, in-memory log that redacts secrets on the way in and
 * drops the oldest entry once [capacity] is exceeded.
 */
public class LogBuffer(
    private val capacity: Int,
    private val clock: Clock,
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
