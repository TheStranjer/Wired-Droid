package zone.thewired.droid.core.data.ranking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.ranking.PersonalModel

/** [PersonalModelStore] kept in [dataStore], one JSON text per account. */
internal class DataStorePersonalModelStore(
    /** Where the models are kept. */
    private val dataStore: DataStore<Preferences>,
) : PersonalModelStore {
    override suspend fun model(account: AccountKey): PersonalModel? {
        val text = dataStore.data.first()[stringPreferencesKey(account.storageKey)] ?: return null
        return decodeModel(text)
    }

    override suspend fun save(
        account: AccountKey,
        model: PersonalModel,
    ) {
        val _ = dataStore.edit { it[stringPreferencesKey(account.storageKey)] = Json.encodeToString(model) }
    }

    /** The model [text] holds, or null when it is not one. */
    private fun decodeModel(text: String): PersonalModel? =
        try {
            Json.decodeFromString<PersonalModel>(text)
        } catch (ignored: IllegalArgumentException) {
            // A SerializationException is an IllegalArgumentException, so this covers text that is not JSON too.
            null
        }
}
