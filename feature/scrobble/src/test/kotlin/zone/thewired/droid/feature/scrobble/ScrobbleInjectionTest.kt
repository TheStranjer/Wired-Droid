package zone.thewired.droid.feature.scrobble

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.testing.mockHttpClient
import zone.thewired.droid.core.trackinfo.LookupResult
import zone.thewired.droid.core.trackinfo.TrackLookupChain
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ScrobbleInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var accounts: AccountRepository

    @Inject
    lateinit var lookups: TrackLookupChain

    @Inject
    lateinit var log: LogSink

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides what the view model needs`() {
        val viewModel =
            ScrobbleViewModel(
                account = SampleData.accountKey().storageKey,
                link = null,
                sessions = sessions,
                accounts = accounts,
                lookups = lookups,
                log = log,
            )
        assertEquals(LookupState.Idle, viewModel.state.value.lookup)
    }

    @Test
    fun `the injected chain tries YouTube for its links only`() {
        runBlocking {
            assertEquals<LookupResult>(LookupResult.NotHandled, lookups.lookup("https://example.com/"))
            assertIs<LookupResult.Failed>(lookups.lookup("https://youtu.be/dQw4w9WgXcQ"))
        }
    }

    /** What the app module provides and the library modules do not: the protocol registry, the log and HTTP. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }

        @Provides
        fun http(): HttpClient = mockHttpClient(emptyMap())
    }
}
