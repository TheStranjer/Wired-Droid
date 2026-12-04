package zone.thewired.droid.feature.notifications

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
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.notifications.UnreadNotifications
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertSame

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class NotificationsInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var hub: StreamHub

    @Inject
    lateinit var unread: UnreadNotifications

    @Inject
    lateinit var log: LogSink

    @Inject
    lateinit var store: PostStore

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides the session provider the view model needs`() {
        val viewModel =
            NotificationsViewModel(
                account = SampleData.accountKey().storageKey,
                sessions = sessions,
                hub = hub,
                unread = unread,
                store = store,
                signals = RefreshSignals(log),
                log = log,
            )
        assertSame(viewModel.notifications, viewModel.notifications)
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
