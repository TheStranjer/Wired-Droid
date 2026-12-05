package zone.thewired.droid.feature.autoscrobble

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.datastore.AutoScrobbleOptIn
import zone.thewired.droid.core.datastore.AutoScrobbleSettings
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** When the keep-listening service is started and stopped. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DefaultKeepListeningTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val log = AutoScrobbleFixtures.RecordingLog()
    private val service = KeepListeningService::class.java.name
    private val kept = AutoScrobbleSettings(optIn = AutoScrobbleOptIn.On, isKeptListening = true)

    /** The services the recording start was asked for. */
    private val started = mutableListOf<String?>()

    /** Syncs once with [settings] stored, starting the service through [start]. */
    private fun TestScope.sync(
        settings: AutoScrobbleSettings,
        start: (Intent) -> Unit = { started += it.component?.className },
    ) {
        DefaultKeepListening(
            context = application,
            settings = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(settings),
            scope = backgroundScope,
            log = log,
            start = start,
        ).sync()
        runCurrent()
    }

    /** Checks that syncing with [settings] stops the service and starts nothing. */
    private fun TestScope.assertStopped(settings: AutoScrobbleSettings) {
        sync(settings)

        assertEquals(service, shadowOf(application).nextStoppedService?.component?.className)
        assertEquals(emptyList<String?>(), started)
        assertEquals(listOf("Info NowPlaying: keep-listening service stopped"), log.lines.toList())
    }

    @Test
    fun `starts the service when opted in and kept`() =
        runTest {
            sync(kept)

            assertEquals(listOf<String?>(service), started)
            assertNull(shadowOf(application).nextStoppedService)
            assertEquals(listOf("Info NowPlaying: keep-listening service started"), log.lines.toList())
        }

    @Test
    fun `stops the service when not kept`() = runTest { assertStopped(kept.copy(isKeptListening = false)) }

    @Test
    fun `stops the service when opted out`() = runTest { assertStopped(kept.copy(optIn = AutoScrobbleOptIn.Off)) }

    @Test
    fun `logs a refused start`() =
        runTest {
            sync(settings = kept, start = { throw IllegalStateException("in the background") })

            assertEquals(
                listOf("Warn NowPlaying: keep-listening service not started: IllegalStateException"),
                log.lines.toList(),
            )
        }

    @Test
    fun `the module's switch starts the service in the foreground`() =
        runTest {
            val keeper =
                AutoScrobbleModule.keepListening(
                    context = application,
                    settings = AutoScrobbleTestDoubles.FakeAutoScrobbleRepository(kept),
                    scope = backgroundScope,
                    log = log,
                )
            assertIs<DefaultKeepListening>(keeper)

            keeper.sync()
            runCurrent()

            assertEquals(service, shadowOf(application).nextStartedService?.component?.className)
        }
}
