package zone.thewired.droid.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.TestDoubles.FakeAdapter
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.datastore.DataStoreAppSettingsRepository
import zone.thewired.droid.core.protocol.ProtocolRegistry
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DataModuleTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `provides a repository and a provider that work together`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataModule.accountPreferences(context)
            val tokens = RecordingTokenStore()
            val settings =
                DataStoreAppSettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) {
                        File(folder.root, "settings.preferences_pb")
                    },
                )
            val repository = DataModule.accountRepository(dataStore, tokens, settings)
            val provider = DataModule.sessionProvider(ProtocolRegistry(setOf(FakeAdapter())), tokens, repository)
            val alice = account("1")
            repository.add(alice, "token-a")
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(alice.key, provider.session(alice.key)?.account)
        }
}
