package zone.thewired.droid.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.sync.ServerRefresh

/** Gives the application the server refresh, which it cannot have injected into itself. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ServerRefreshEntryPoint {
    /** The refresh of the accounts' server capabilities. */
    fun serverRefresh(): ServerRefresh
}
