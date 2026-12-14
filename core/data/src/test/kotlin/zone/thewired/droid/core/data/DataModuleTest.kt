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
import zone.thewired.droid.core.data.TestDoubles.MemoryAccountRepository
import zone.thewired.droid.core.data.TestDoubles.RecordingDeviceImpressionDao
import zone.thewired.droid.core.data.TestDoubles.RecordingSeenPostDao
import zone.thewired.droid.core.data.TestDoubles.RecordingTimelineCache
import zone.thewired.droid.core.data.TestDoubles.RecordingTokenStore
import zone.thewired.droid.core.data.TestDoubles.account
import zone.thewired.droid.core.data.signin.CompleteResult
import zone.thewired.droid.core.data.signin.SignInCoordinatorModule
import zone.thewired.droid.core.data.signin.SignInDoubles
import zone.thewired.droid.core.datastore.DataStoreAppSettingsRepository
import zone.thewired.droid.core.datastore.TinkTokenCipher
import zone.thewired.droid.core.protocol.ProtocolRegistry
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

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
            val stored =
                DataModule.dataStoreAccountRepository(
                    dataStore = dataStore,
                    tokens = tokens,
                    settings = settings,
                    cache = RecordingTimelineCache(),
                    reading = AccountReadingRecords(RecordingDeviceImpressionDao(), RecordingSeenPostDao()),
                )
            val repository = DataModule.accountRepository(stored)
            assertSame<Any>(repository, DataModule.accountServerUpdates(stored))
            val provider = DataModule.sessionProvider(ProtocolRegistry(setOf(FakeAdapter())), tokens, repository)
            val alice = account("1")
            repository.add(alice, "token-a")
            assertEquals(listOf(alice), repository.accounts.first())
            assertEquals(alice.key, provider.session(alice.key)?.account)
        }

    @Test
    fun `provides a coordinator that keeps its sign in in the encrypted store`() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dataStore = DataModule.pendingSignInPreferences(context)
            val store = DataModule.pendingSignInStore(dataStore, TinkTokenCipher(context))
            val coordinator =
                SignInCoordinatorModule.signInCoordinator(
                    registry = ProtocolRegistry(setOf(FakeAdapter())),
                    accounts = MemoryAccountRepository(),
                    pending = store,
                    redirectUri = "app://oauth",
                    tokens = RecordingTokenStore(),
                )
            assertEquals(CompleteResult.NothingPending, coordinator.complete("app://oauth?code=c"))
            store.save(SignInDoubles.pending)
            assertEquals(SignInDoubles.pending, store.load())
        }
}
