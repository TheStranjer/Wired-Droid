package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNotificationListenerService
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.ProtocolRegistry
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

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
    fun `watches while connected and asks to be bound again`() =
        runTest {
            val service = Robolectric.buildService(NowPlayingListener::class.java).create().get()
            val before = ShadowNotificationListenerService.getRebindRequestCount()

            service.onListenerConnected()
            assertEquals(true, connection().hasConnection.value)
            service.onListenerDisconnected()
            assertEquals(false, connection().hasConnection.value)

            // The auto-scrobbler handles the connection on its own thread.
            assertEquals(true, scrobbler().hasAccess.first { it == true })
            assertContains(AppProvidedModule.log.lines, "Info NowPlaying: connected")
            assertContains(AppProvidedModule.log.lines, "Info NowPlaying: listener connected")
            assertContains(AppProvidedModule.log.lines, "Warn NowPlaying: listener disconnected; rebind requested")
            assertEquals(before + 1, ShadowNotificationListenerService.getRebindRequestCount())
        }

    @Test
    fun `hilt gives the service the one auto-scrobbler`() {
        assertSame(scrobbler(), scrobbler())
    }

    @Test
    fun `hilt gives the application the listen prompts`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AutoScrobbleEntryPoint::class.java)

        assertIs<ListenPrompts>(entryPoint.listenPrompts())
    }

    @Test
    fun `hilt gives the application the one listener recovery`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AutoScrobbleEntryPoint::class.java)

        assertIs<DefaultListenerRecovery>(entryPoint.listenerRecovery())
        assertSame(entryPoint.listenerRecovery(), entryPoint.listenerRecovery())
    }

    @Test
    fun `hilt reads notification access from the system`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AccessEntryPoint::class.java)

        assertIs<SystemListenerAccess>(entryPoint.listenerAccess())
    }

    @Test
    fun `hilt names apps from the package manager`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AccessEntryPoint::class.java)

        assertIs<PackageManagerPlayerLabels>(entryPoint.playerLabels())
    }

    @Test
    fun `hilt gives the pick the auto-scrobbler's contest`() {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, ContestEntryPoint::class.java)

        assertSame<Any>(entryPoint.snapshotSink(), entryPoint.playerContest())
    }

    /** The connection the service reports to, from the object graph. */
    private fun connection(): ListenerConnection {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AutoScrobbleEntryPoint::class.java)
        return entryPoint.listenerConnection()
    }

    /** The sink the service gets from the object graph, which must be the auto-scrobbler. */
    private fun scrobbler(): AutoScrobbler {
        val context: Application = ApplicationProvider.getApplicationContext()
        val entryPoint = EntryPointAccessors.fromApplication(context, AutoScrobbleEntryPoint::class.java)
        val sink = entryPoint.snapshotSink()
        assertIs<AutoScrobbler>(sink)
        return sink
    }

    /** Reads what the settings screen needs from the system out of the object graph. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AccessEntryPoint {
        /** What tells the settings screen whether notification access is on. */
        fun listenerAccess(): ListenerAccess

        /** What names the apps on the settings screen. */
        fun playerLabels(): PlayerLabels
    }

    /** Reads the two faces of the auto-scrobbler out of the object graph. */
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ContestEntryPoint {
        /** Where the service's watcher reports. */
        fun snapshotSink(): PlaySnapshotSink

        /** Where the players compete to count. */
        fun playerContest(): PlayerContest
    }

    /** What the app module provides and the library modules do not: the protocol registry and the log. */
    @Module
    @InstallIn(SingletonComponent::class)
    object AppProvidedModule {
        /** The log the tests read back. */
        internal val log = AutoScrobbleFixtures.RecordingLog()

        /** A registry with no protocols. */
        @Provides
        fun registry(): ProtocolRegistry = ProtocolRegistry(emptySet())

        /** The app's log. */
        @Provides
        fun logSink(): LogSink = log
    }
}
