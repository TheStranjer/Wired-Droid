package zone.thewired.droid.core.logging

/** Where other modules write log messages, without knowing how they are kept. */
public fun interface LogSink {
    /** Records [message] from the component [tag] at [level]. */
    public fun log(
        level: LogLevel,
        tag: String,
        message: String,
    )
}
