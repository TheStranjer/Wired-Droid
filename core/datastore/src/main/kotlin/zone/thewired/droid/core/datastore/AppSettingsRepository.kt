package zone.thewired.droid.core.datastore

import kotlinx.coroutines.flow.Flow

/** Reads and changes the [AppSettings]. */
public interface AppSettingsRepository {
    /** The current settings; emits again after every change. */
    public val settings: Flow<AppSettings>

    /** Replaces the settings with the result of [transform] applied to the current ones. */
    public suspend fun update(transform: (AppSettings) -> AppSettings)
}
