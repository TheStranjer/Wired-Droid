package zone.thewired.droid.core.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.ProtocolId
import zone.thewired.droid.core.model.ServerAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class DataStoreModuleTest {
    @Test
    fun `provides a store that round-trips a token`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataStoreModule.tokenPreferences(context)
            val store = DataStoreModule.tokenStore(dataStore, DataStoreModule.tokenCipher(context))
            val account = AccountKey(ProtocolId("proto"), ServerAddress("example.social"), "1")
            store.save(account, "token-a")
            assertEquals("token-a", store.load(account))
        }

    @Test
    fun `provides a repository that round-trips the settings`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataStoreModule.settingsPreferences(context)
            val repository = DataStoreModule.appSettingsRepository(dataStore)
            assertEquals(AppSettings(), repository.settings.first())
            repository.update { it.copy(themeId = "lain") }
            assertEquals("lain", repository.settings.first().themeId)
        }

    @Test
    fun `provides a push mark store that round-trips a value`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataStoreModule.pushMarkPreferences(context)
            val store = DataStoreModule.pushMarkStore(dataStore)
            assertNull(store.lastShown("a"))
            store.setLastShown("a", "1")
            assertEquals("1", store.lastShown("a"))
        }

    @Test
    fun `provides a push registration store that round-trips a set`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataStoreModule.pushMarkPreferences(context)
            val store = DataStoreModule.pushRegistrationStore(dataStore)
            assertEquals(emptySet(), store.registered())
            store.setRegistered(setOf("a"))
            assertEquals(setOf("a"), store.registered())
        }

    @Test
    fun `provides an auto-scrobble repository that answers the defaults`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataStoreModule.autoScrobblePreferences(context)
            val repository = DataStoreModule.autoScrobbleRepository(dataStore)
            assertEquals(AutoScrobbleSettings(), repository.settings.first())
        }
}
