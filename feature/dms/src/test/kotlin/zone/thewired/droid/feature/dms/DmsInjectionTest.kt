package zone.thewired.droid.feature.dms

import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class DmsInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var hub: StreamHub

    @Inject
    lateinit var log: LogSink

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides the session provider the view models need`() {
        val account = SampleData.accountKey().storageKey
        assertEquals(
            MessagesSection.Conversations,
            MessagesViewModel(account = account, sessions = sessions, hub = hub, log = log).state.value.section,
        )
        val chat =
            ChatViewModel(
                account = account,
                chatId = "c1",
                sessions = sessions,
                hub = hub,
                savedState = SavedStateHandle(),
                log = log,
            )
        assertEquals("1", chat.state.value.ownId)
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
