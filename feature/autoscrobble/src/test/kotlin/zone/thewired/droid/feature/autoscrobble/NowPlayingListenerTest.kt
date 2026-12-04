package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNotificationListenerService
import zone.thewired.droid.core.logging.LogSink
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The listener service, wired through Hilt. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class NowPlayingListenerTest {
    /** Builds the object graph for each test. */
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Before
    fun setUp() {
        AppProvidedModule.log.lines.clear()
    }

    @Test
    fun `watches while connected and asks to be bound again`() {
        val service = Robolectric.buildService(NowPlayingListener::class.java).create().get()
        val before = ShadowNotificationListenerService.getRebindRequestCount()

        service.onListenerConnected()
        service.onListenerDisconnected()

        assertContains(AppProvidedModule.log.lines, "Debug NowPlaying: connected")
        assertEquals(before + 1, ShadowNotificationListenerService.getRebindRequestCount())
    }

    @Test
    fun `hilt gives the service the logging sink`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AutoScrobbleEntryPoint::class.java)

        assertIs<LoggingSnapshotSink>(entryPoint.snapshotSink())
    }

    /** What the app module provides and this module does not: the log. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        /** The log the tests read back. */
        internal val log = AutoScrobbleFixtures.RecordingLog()

        /** The app's log. */
        @Provides
        fun logSink(): LogSink = log
    }
}
