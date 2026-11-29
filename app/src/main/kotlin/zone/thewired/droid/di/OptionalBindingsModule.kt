package zone.thewired.droid.di

import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.logging.LogSink

/**
 * Declares the bindings the app can run without, so a module that wants one
 * receives an empty `Optional` until another module provides it.
 */
@Module
@InstallIn(SingletonComponent::class)
interface OptionalBindingsModule {
    /** Where protocol modules write their logs; absent until the app provides its log buffer. */
    @BindsOptionalOf
    fun logSink(): LogSink
}
