package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DataStoreDisplayedNotificationStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val early = Instant.fromEpochMilliseconds(1_700_000_000_123)
    private val late = Instant.fromEpochMilliseconds(1_700_000_060_456)

    private fun TestScope.openDataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "push_marks.preferences_pb")
        }

    private fun TestScope.openStore() = DataStoreDisplayedNotificationStore(openDataStore())

    @Test
    fun `an empty store has nothing displayed`() =
        runTest {
            assertEquals(emptyMap(), openStore().displayed("a"))
        }

    @Test
    fun `added ids are read back with when they were added`() =
        runTest {
            val store = openStore()
            store.add("a", listOf("1", "2"), early)
            assertEquals(mapOf("1" to early, "2" to early), store.displayed("a"))
        }

    @Test
    fun `adding an id again moves its time`() =
        runTest {
            val store = openStore()
            store.add("a", listOf("1", "2"), early)
            store.add("a", listOf("1"), late)
            assertEquals(mapOf("1" to late, "2" to early), store.displayed("a"))
        }

    @Test
    fun `removing drops only those ids, and the last removal drops the key`() =
        runTest {
            val dataStore = openDataStore()
            val store = DataStoreDisplayedNotificationStore(dataStore)
            val key = stringSetPreferencesKey("displayed_a")
            store.add("a", listOf("1", "2"), early)

            store.remove("a", listOf("1"))
            assertEquals(mapOf("2" to early), store.displayed("a"))

            store.remove("a", listOf("2"))
            assertEquals(false, key in dataStore.data.first())
        }

    @Test
    fun `accounts are independent`() =
        runTest {
            val store = openStore()
            store.add("a", listOf("1"), early)
            store.add("b", listOf("1"), late)
            store.remove("a", listOf("1"))
            assertEquals(emptyMap(), store.displayed("a"))
            assertEquals(mapOf("1" to late), store.displayed("b"))
        }

    @Test
    fun `an entry that cannot be read is skipped`() =
        runTest {
            val dataStore = openDataStore()
            dataStore.edit { it[stringSetPreferencesKey("displayed_a")] = setOf("oops 9", "5 7") }
            val store = DataStoreDisplayedNotificationStore(dataStore)
            assertEquals(mapOf("7" to Instant.fromEpochMilliseconds(5)), store.displayed("a"))
        }
}
