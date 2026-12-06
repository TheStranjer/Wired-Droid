package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

/** A [PlayProgressStore] that keeps the plays as one JSON string in [dataStore]. */
internal class DataStorePlayProgressStore(
    /** Where the plays are written. */
    private val dataStore: DataStore<Preferences>,
) : PlayProgressStore {
    /** Reads and writes the stored form; unknown fields are ignored so newer versions' data still loads. */
    private val json = Json { ignoreUnknownKeys = true }

    /** The key that holds the saved plays. */
    private val key = stringPreferencesKey("plays")

    override suspend fun saved(): SavedPlays? {
        val stored = dataStore.data.first()[key] ?: return null
        return try {
            json.decodeFromString<SavedPlaysDto>(stored).toModel()
        } catch (ignored: IllegalArgumentException) {
            // A SerializationException is an IllegalArgumentException, so this catches both.
            null
        }
    }

    override suspend fun save(plays: SavedPlays) {
        dataStore.edit { preferences -> preferences[key] = json.encodeToString(plays.toDto()) }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.remove(key) }
    }
}
