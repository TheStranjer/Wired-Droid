package zone.thewired.droid.feature.compose

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ComposeInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var accounts: AccountRepository

    @Inject
    lateinit var reader: MediaReader

    @Inject
    lateinit var log: LogSink

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides what the view model needs`() {
        val viewModel =
            ComposeViewModel(
                account = SampleData.accountKey().storageKey,
                replyToId = null,
                quoteId = null,
                sessions = sessions,
                accounts = accounts,
                reader = reader,
                log = log,
            )
        assertEquals("", viewModel.state.value.text)
    }

    @Test
    fun `hilt provides a reader that goes through the content resolver`() {
        assertIs<ContentResolverMediaReader>(reader)
    }

    /** What the app module provides and the library modules do not: the protocol registry and the log. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }
    }
}
