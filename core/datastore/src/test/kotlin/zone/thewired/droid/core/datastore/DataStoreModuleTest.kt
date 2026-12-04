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
import kotlin.time.Instant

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
    fun `provides a displayed notification store that round-trips an id`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = PushStoreModule.pushMarkPreferences(context)
            val store = DataStoreModule.displayedNotificationStore(dataStore)
            val at = Instant.fromEpochMilliseconds(1L)
            assertEquals(emptyMap(), store.displayed("a"))
            store.add("a", listOf("7"), at)
            assertEquals(mapOf("7" to at), store.displayed("a"))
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
