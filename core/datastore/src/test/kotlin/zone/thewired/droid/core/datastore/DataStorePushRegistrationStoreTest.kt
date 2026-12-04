package zone.thewired.droid.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStorePushRegistrationStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.openDataStore(scope: CoroutineScope = backgroundScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "push_marks.preferences_pb") }

    @Test
    fun `an empty store has no registrations`() =
        runTest {
            assertEquals(emptySet(), DataStorePushRegistrationStore(openDataStore()).registered())
        }

    @Test
    fun `a saved set is read back and replaced by the next`() =
        runTest {
            val store = DataStorePushRegistrationStore(openDataStore())
            store.setRegistered(setOf("a", "b"))
            assertEquals(setOf("a", "b"), store.registered())
            store.setRegistered(setOf("c"))
            assertEquals(setOf("c"), store.registered())
        }

    @Test
    fun `the set lives beside the marks without touching them`() =
        runTest {
            val dataStore = openDataStore()
            val marks = DataStorePushMarkStore(dataStore)
            val registrations = DataStorePushRegistrationStore(dataStore)
            marks.setLastShown("a", "1")
            registrations.setRegistered(setOf("a"))
            assertEquals("1", marks.lastShown("a"))
            assertEquals(setOf("a"), registrations.registered())
        }

    @Test
    fun `a store reopened on the same file still has the set`() =
        runTest {
            val job = Job()
            val first = openDataStore(CoroutineScope(StandardTestDispatcher(testScheduler) + job))
            DataStorePushRegistrationStore(first).setRegistered(setOf("a"))
            // DataStore allows one live instance per file, so the first must be finished before reopening.
            job.cancelAndJoin()
            assertEquals(setOf("a"), DataStorePushRegistrationStore(openDataStore()).registered())
        }
}
