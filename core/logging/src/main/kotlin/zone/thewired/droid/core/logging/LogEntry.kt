package zone.thewired.droid.core.logging

import kotlin.time.Instant

/** One line of the log buffer, already redacted. */
public data class LogEntry(
    /** When the entry was written. */
    val time: Instant,
    /** How severe the entry is. */
    val level: LogLevel,
    /** The component that wrote the entry. */
    val tag: String,
    /** What happened, with secrets replaced. */
    val message: String,
)
