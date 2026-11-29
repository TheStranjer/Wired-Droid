package zone.thewired.droid.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import zone.thewired.droid.core.data.sync.SettingsSync

/** Gives the application the settings sync, which it cannot have injected into itself. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface SettingsSyncEntryPoint {
    /** The sync of the settings with the server. */
    fun settingsSync(): SettingsSync
}
