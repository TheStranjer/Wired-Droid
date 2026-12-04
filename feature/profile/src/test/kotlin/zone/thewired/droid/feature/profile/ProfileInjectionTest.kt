package zone.thewired.droid.feature.profile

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
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import zone.thewired.droid.core.testing.SampleData
import javax.inject.Inject
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class ProfileInjectionTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var sessions: SessionProvider

    @Inject
    lateinit var log: LogSink

    @Inject
    lateinit var store: PostStore

    @Inject
    lateinit var reader: ImageReader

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
    fun `hilt provides the session provider the view model needs`() {
        val viewModel =
            ProfileViewModel(
                account = SampleData.accountKey().storageKey,
                accountId = "7",
                sessions = sessions,
                store = store,
                log = log,
            )
        assertNotNull(viewModel.header.value)
    }

    @Test
    fun `hilt provides what the edit view model needs`() {
        val viewModel =
            EditProfileViewModel(
                account = SampleData.accountKey().storageKey,
                sessions = sessions,
                reader = reader,
                log = log,
            )
        assertTrue(viewModel.state.value.isLoading)
    }

    @Test
    fun `hilt provides what the follow list view model needs`() {
        val viewModel =
            FollowListViewModel(
                account = SampleData.accountKey().storageKey,
                accountId = "7",
                kind = FollowListKind.Followers,
                sessions = sessions,
                log = log,
            )
        assertNotNull(viewModel)
    }

    @Test
    fun `hilt provides a reader that goes through the content resolver`() {
        assertIs<ContentResolverImageReader>(reader)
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
