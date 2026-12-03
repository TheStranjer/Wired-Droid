package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** A [PushMarkStore] that keeps the marks in [dataStore]. */
internal class DataStorePushMarkStore(
    /** Where the marks are written. */
    private val dataStore: DataStore<Preferences>,
) : PushMarkStore {
    override suspend fun lastShown(account: String): String? = dataStore.data.first()[keyFor(account)]

    override suspend fun setLastShown(
        account: String,
        notificationId: String,
    ) {
        dataStore.edit { preferences -> preferences[keyFor(account)] = notificationId }
    }

    override suspend fun forget(account: String) {
        dataStore.edit { preferences -> preferences.remove(keyFor(account)) }
    }

    /** The key that holds the mark of [account]. */
    private fun keyFor(account: String): Preferences.Key<String> = stringPreferencesKey("last_shown_$account")
}
