package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlin.time.Instant

/**
 * A [DisplayedNotificationStore] that keeps one string set per account in [dataStore], each entry the
 * epoch milliseconds it was added, a space and the notification id.
 */
internal class DataStoreDisplayedNotificationStore(
    /** Where the entries are written. */
    private val dataStore: DataStore<Preferences>,
) : DisplayedNotificationStore {
    /** The entries of [account]; one whose time cannot be read is left out. */
    override suspend fun displayed(account: String): Map<String, Instant> =
        dataStore.data
            .first()[keyFor(account)]
            .orEmpty()
            .asSequence()
            .mapNotNull(::parse)
            .toMap()

    /** Writes an entry for each of [ids], replacing the one it already had. */
    override suspend fun add(
        account: String,
        ids: Collection<String>,
        at: Instant,
    ) {
        val key = keyFor(account)
        val replaced = ids.toSet()
        val added = replaced.map { id -> "${at.toEpochMilliseconds()} $id" }
        dataStore.edit { preferences ->
            val kept = preferences[key].orEmpty().filterNot { it.substringAfter(' ') in replaced }
            preferences[key] = (kept + added).toSet()
        }
    }

    /** Drops the entries of [ids], and the key with them when none is left. */
    override suspend fun remove(
        account: String,
        ids: Collection<String>,
    ) {
        val key = keyFor(account)
        val removed = ids.toSet()
        dataStore.edit { preferences ->
            val kept = preferences[key].orEmpty().filterNot { it.substringAfter(' ') in removed }
            if (kept.isEmpty()) {
                preferences.remove(key)
            } else {
                preferences[key] = kept.toSet()
            }
        }
    }

    /** The id of [entry] and when it was added; null when its time cannot be read. */
    private fun parse(entry: String): Pair<String, Instant>? =
        entry.substringBefore(' ').toLongOrNull()?.let { millis ->
            entry.substringAfter(' ') to Instant.fromEpochMilliseconds(millis)
        }

    /** The key that holds the displayed notifications of [account]. */
    private fun keyFor(account: String): Preferences.Key<Set<String>> = stringSetPreferencesKey("displayed_$account")
}
