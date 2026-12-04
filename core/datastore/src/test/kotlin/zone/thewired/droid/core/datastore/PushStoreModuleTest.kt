package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class PushStoreModuleTest {
    @Test
    fun `provides a push mark store that round-trips a value`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = PushStoreModule.pushMarkPreferences(context)
            val store = PushStoreModule.pushMarkStore(dataStore)
            assertNull(store.lastShown("a"))
            store.setLastShown("a", "1")
            assertEquals("1", store.lastShown("a"))
        }

    @Test
    fun `provides a push registration store that round-trips a set`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = PushStoreModule.pushMarkPreferences(context)
            val store = PushStoreModule.pushRegistrationStore(dataStore)
            assertEquals(emptySet(), store.registered())
            store.setRegistered(setOf("a"))
            assertEquals(setOf("a"), store.registered())
        }
}
