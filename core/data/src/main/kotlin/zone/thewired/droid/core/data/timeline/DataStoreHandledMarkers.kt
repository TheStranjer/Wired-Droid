package zone.thewired.droid.core.data.timeline

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.first
import zone.thewired.droid.core.model.AccountKey

/** [HandledMarkers] kept in [dataStore], one number per account. */
internal class DataStoreHandledMarkers(
    /** Where the versions are kept. */
    private val dataStore: DataStore<Preferences>,
) : HandledMarkers {
    override suspend fun version(account: AccountKey): Long? =
        dataStore.data.first()[longPreferencesKey(account.storageKey)]

    override suspend fun save(
        account: AccountKey,
        version: Long,
    ) {
        val _ = dataStore.edit { it[longPreferencesKey(account.storageKey)] = version }
    }
}
