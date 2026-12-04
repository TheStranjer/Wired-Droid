package zone.thewired.droid.core.datastore

import kotlinx.coroutines.flow.Flow

/** Where the auto-scrobble settings are kept. */
public interface AutoScrobbleRepository {
    /** The settings, as stored; the defaults until something is stored. */
    public val settings: Flow<AutoScrobbleSettings>

    /** Applies [transform] to the stored settings, in one write. */
    public suspend fun update(transform: (AutoScrobbleSettings) -> AutoScrobbleSettings)
}
