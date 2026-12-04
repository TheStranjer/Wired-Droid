package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A [DraftStore] that keeps each account's drafts as one JSON list in [dataStore]. */
internal class DataStoreDraftStore(
    /** Where the drafts are written. */
    private val dataStore: DataStore<Preferences>,
) : DraftStore {
    /** Reads and writes the stored form; unknown fields are ignored so newer versions' data still loads. */
    private val json = Json { ignoreUnknownKeys = true }

    override fun drafts(account: String): Flow<List<StoredDraft>> =
        dataStore.data.map { preferences -> read(preferences, account).sortedByDescending { it.savedAt } }

    override suspend fun draft(
        account: String,
        context: String,
    ): StoredDraft? = read(dataStore.data.first(), account).firstOrNull { it.context == context }

    override suspend fun save(
        account: String,
        draft: StoredDraft,
    ) {
        dataStore.edit { preferences ->
            val others = read(preferences, account).filterNot { it.context == draft.context }
            write(preferences, account, others + draft)
        }
    }

    override suspend fun delete(
        account: String,
        context: String,
    ) {
        dataStore.edit { preferences ->
            write(preferences, account, read(preferences, account).filterNot { it.context == context })
        }
    }

    /** The key that holds the drafts of [account]. */
    private fun keyFor(account: String): Preferences.Key<String> = stringPreferencesKey("drafts_$account")

    /** The drafts of [account] in [preferences]; none when nothing is stored or the JSON is damaged. */
    private fun read(
        preferences: Preferences,
        account: String,
    ): List<StoredDraft> {
        val stored = preferences[keyFor(account)] ?: return emptyList()
        return try {
            json.decodeFromString<List<StoredDraftDto>>(stored).map { it.toDraft() }
        } catch (ignored: SerializationException) {
            emptyList()
        }
    }

    /** Puts [drafts] in [preferences] as the drafts of [account]; an empty list removes the entry. */
    private fun write(
        preferences: MutablePreferences,
        account: String,
        drafts: List<StoredDraft>,
    ) {
        if (drafts.isEmpty()) {
            preferences.remove(keyFor(account))
        } else {
            preferences[keyFor(account)] = json.encodeToString(drafts.map { it.toDto() })
        }
    }
}
