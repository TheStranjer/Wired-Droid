package zone.thewired.droid.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
import kotlin.test.assertNull

class DataStorePushMarkStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.openStore(scope: CoroutineScope = backgroundScope) =
        DataStorePushMarkStore(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "push_marks.preferences_pb") },
        )

    @Test
    fun `an empty store answers null`() =
        runTest {
            assertNull(openStore().lastShown("a"))
        }

    @Test
    fun `a set value is read back`() =
        runTest {
            val store = openStore()
            store.setLastShown("a", "1")
            assertEquals("1", store.lastShown("a"))
        }

    @Test
    fun `a second set replaces the first`() =
        runTest {
            val store = openStore()
            store.setLastShown("a", "1")
            store.setLastShown("a", "2")
            assertEquals("2", store.lastShown("a"))
        }

    @Test
    fun `two accounts are independent`() =
        runTest {
            val store = openStore()
            store.setLastShown("a", "1")
            store.setLastShown("b", "2")
            assertEquals("1", store.lastShown("a"))
            assertEquals("2", store.lastShown("b"))
        }

    @Test
    fun `forget clears one account and leaves the other`() =
        runTest {
            val store = openStore()
            store.setLastShown("a", "1")
            store.setLastShown("b", "2")
            store.forget("a")
            assertNull(store.lastShown("a"))
            assertEquals("2", store.lastShown("b"))
        }

    @Test
    fun `a store reopened on the same file still has the value`() =
        runTest {
            val job = Job()
            openStore(CoroutineScope(StandardTestDispatcher(testScheduler) + job)).setLastShown("a", "1")
            // DataStore allows one live instance per file, so the first must be finished before reopening.
            job.cancelAndJoin()
            assertEquals("1", openStore().lastShown("a"))
        }
}
