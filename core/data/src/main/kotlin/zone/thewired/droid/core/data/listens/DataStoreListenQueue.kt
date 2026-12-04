package zone.thewired.droid.core.data.listens

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import zone.thewired.droid.core.protocol.session.ScrobbleDraft

/** A [ListenQueue] that keeps the listens as JSON in [dataStore]. */
internal class DataStoreListenQueue(
    /** Where the queue is written. */
    private val dataStore: DataStore<Preferences>,
) : ListenQueue {
    override val listens: Flow<List<PendingListen>> = dataStore.data.map { it.toListens() }

    override suspend fun add(listen: PendingListen) {
        change { list -> (list.filterNot { it.id == listen.id } + listen).takeLast(ListenQueue.MAX_LISTENS) }
    }

    override suspend fun confirm(
        id: String,
        draft: ScrobbleDraft,
    ) {
        change { list -> list.map { if (it.id == id) it.copy(draft = draft, isConfirmed = true) else it } }
    }

    override suspend fun discard(id: String) {
        change { list -> list.filterNot { it.id == id } }
    }

    override suspend fun markDone(
        id: String,
        account: String,
    ) {
        change { list ->
            list.mapNotNull { listen ->
                if (listen.id == id) {
                    listen.copy(accounts = listen.accounts - account).takeIf { it.accounts.isNotEmpty() }
                } else {
                    listen
                }
            }
        }
    }

    /** Replaces the stored list with what [transform] makes of it, in one edit. */
    private suspend fun change(transform: (List<PendingListen>) -> List<PendingListen>) {
        dataStore.edit { preferences ->
            val updated = transform(preferences.toListens())
            preferences[LISTENS] = JSON.encodeToString(LIST, updated.map { it.toDto() })
        }
    }

    /** The listens these preferences hold; none when nothing is stored or the JSON is corrupt. */
    private fun Preferences.toListens(): List<PendingListen> {
        val text = this[LISTENS] ?: return emptyList()
        return try {
            JSON.decodeFromString(LIST, text).map { it.toListen() }
        } catch (ignored: SerializationException) {
            emptyList()
        }
    }

    private companion object {
        /** The key of the listen list. */
        val LISTENS = stringPreferencesKey("listens")

        /** Reads and writes the stored form; unknown fields are ignored so newer versions' data still loads. */
        val JSON = Json { ignoreUnknownKeys = true }

        /** The serializer of the stored listen list. */
        val LIST = ListSerializer(PendingListenDto.serializer())
    }
}
