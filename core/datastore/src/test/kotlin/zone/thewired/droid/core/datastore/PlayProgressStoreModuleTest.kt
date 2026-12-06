package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class PlayProgressStoreModuleTest {
    @Test
    fun `provides a play progress store that round-trips a value`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = PlayProgressStoreModule.playProgressPreferences(context)
            val store = PlayProgressStoreModule.playProgressStore(dataStore)
            val saved = SavedPlays(savedAt = Instant.fromEpochMilliseconds(1_000), plays = emptyMap())
            assertNull(store.saved())
            store.save(saved)
            assertEquals(saved, store.saved())
        }
}
