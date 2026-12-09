package zone.thewired.droid.core.update

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class InstallResultReceiverTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val application: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        InstallResults.log = diagnostics.log
    }

    private fun status(code: Int): Intent = Intent().putExtra(PackageInstaller.EXTRA_STATUS, code)

    private fun receive(intent: Intent) {
        InstallResultReceiver().onReceive(application, intent)
    }

    private fun TestScope.collectOutcomes(): List<InstallOutcome> {
        val outcomes = mutableListOf<InstallOutcome>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            InstallResults.outcomes.collect { outcomes += it }
        }
        return outcomes
    }

    @Test
    fun `starts the confirmation the system asks for`() =
        runTest {
            val outcomes = collectOutcomes()
            val confirmation = Intent("test.CONFIRM")
            receive(status(PackageInstaller.STATUS_PENDING_USER_ACTION).putExtra(Intent.EXTRA_INTENT, confirmation))
            val started = assertNotNull(shadowOf(application).nextStartedActivity)
            assertEquals("test.CONFIRM", started.action)
            assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, started.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
            assertEquals(emptyList(), outcomes)
        }

    @Test
    fun `fails when there is no confirmation to show`() =
        runTest {
            val outcomes = collectOutcomes()
            receive(status(PackageInstaller.STATUS_PENDING_USER_ACTION))
            assertNull(shadowOf(application).nextStartedActivity)
            assertEquals(listOf<InstallOutcome>(InstallOutcome.Failed("no confirmation to show")), outcomes)
        }

    @Test
    fun `posts success`() =
        runTest {
            val outcomes = collectOutcomes()
            receive(status(PackageInstaller.STATUS_SUCCESS))
            assertEquals(listOf<InstallOutcome>(InstallOutcome.Installed), outcomes)
        }

    @Test
    fun `posts a failure with the system's message`() =
        runTest {
            val outcomes = collectOutcomes()
            receive(
                status(PackageInstaller.STATUS_FAILURE)
                    .putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "no room"),
            )
            assertEquals(listOf<InstallOutcome>(InstallOutcome.Failed("no room")), outcomes)
        }
}
