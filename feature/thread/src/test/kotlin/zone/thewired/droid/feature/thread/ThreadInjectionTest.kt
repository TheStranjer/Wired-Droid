package zone.thewired.droid.feature.thread

import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.data.refresh.RefreshSignals
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.EngagementKind
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ThreadInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var log: LogSink

    @Inject
    lateinit var store: PostStore

    @Before
    fun setUp() {
        // The loads stay queued, so each view model is still loading when the test looks.
        Dispatchers.setMain(StandardTestDispatcher())
        hilt.inject()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `hilt provides what the view model needs`() {
        val viewModel =
            ThreadViewModel(
                account = SampleData.accountKey().storageKey,
                postId = "3",
                sessions = sessions,
                store = store,
                signals = RefreshSignals(log),
                log = log,
            )
        assertEquals(ThreadUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `hilt provides what the engagement view model needs`() {
        val viewModel =
            EngagementViewModel(
                account = SampleData.accountKey().storageKey,
                postId = "3",
                kind = EngagementKind.Favourites,
                sessions = sessions,
                log = log,
            )
        assertEquals(EngagementUiState.Loading, viewModel.state.value)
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
