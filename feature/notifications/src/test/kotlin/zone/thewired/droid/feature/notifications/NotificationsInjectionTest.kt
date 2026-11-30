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
import zone.thewired.droid.core.data.streaming.StreamHub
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

    @Before
    fun setUp() {
        hilt.inject()
    }

    @Test
    fun `hilt provides the session provider the view model needs`() {
        val viewModel =
            NotificationsViewModel(account = SampleData.accountKey().storageKey, sessions = sessions, hub = hub)
        assertSame(viewModel.notifications, viewModel.notifications)
    }

    /** What the app module provides and the library modules do not: the protocol registry. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())
    }
}
