package zone.thewired.droid.feature.timeline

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
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class TimelineInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var hub: StreamHub

    @Inject
    lateinit var log: LogSink

    @Inject
    lateinit var store: PostStore

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides the session provider and stream hub the view model needs`() {
        val viewModel =
            TimelineViewModel(
                account = SampleData.accountKey().storageKey,
                initialKind = TimelineKind.Local,
                sessions = sessions,
                hub = hub,
                store = store,
                signals = RefreshSignals(log),
                log = log,
            )
        assertEquals(TimelineKind.Local, viewModel.state.value.kind)
    }

    /** What the app module provides and the library modules do not: the protocol registry. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        @Provides
        fun logSink(): LogSink = LogSink { _, _, _ -> }
    }
}
