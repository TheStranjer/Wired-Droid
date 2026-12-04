package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/** A [PushRegistrationStore] that keeps the set in [dataStore], beside the push marks. */
internal class DataStorePushRegistrationStore(
    /** Where the set is written. */
    private val dataStore: DataStore<Preferences>,
) : PushRegistrationStore {
    override suspend fun registered(): Set<String> = dataStore.data.first()[REGISTERED].orEmpty()

    override suspend fun setRegistered(accounts: Set<String>) {
        dataStore.edit { preferences -> preferences[REGISTERED] = accounts }
    }

    private companion object {
        /** The key that holds the set; the marks' keys all start with `last_shown_`, so it cannot clash. */
        val REGISTERED: Preferences.Key<Set<String>> = stringSetPreferencesKey("registered")
    }
}
