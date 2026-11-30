package zone.thewired.droid.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.BuildConfig
import zone.thewired.droid.core.logging.LogBuffer
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Provides the app-wide log (decision 15): one bounded in-memory buffer that every module
 * writes to through [LogSink] and that Settings shares when someone reports a problem.
 */
@Module
@InstallIn(SingletonComponent::class)
object LoggingModule {
    /** How many log entries the buffer keeps before it drops the oldest. */
    private const val LOG_CAPACITY = 2_000

    /**
     * The one log buffer, stamped with the system clock. Debug builds keep the step-by-step
     * debug trace too; release builds keep info and up.
     */
    @Provides
    @Singleton
    fun logBuffer(): LogBuffer =
        LogBuffer(
            capacity = LOG_CAPACITY,
            clock = Clock.System,
            minimumLevel = if (BuildConfig.DEBUG) LogLevel.Debug else LogLevel.Info,
        )

    /** Where modules write their logs: the app's [buffer]. */
    @Provides
    fun logSink(buffer: LogBuffer): LogSink = buffer
}
