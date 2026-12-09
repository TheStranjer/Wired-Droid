package zone.thewired.droid.core.update

import android.content.Context
import android.content.pm.PackageInstaller
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import zone.thewired.droid.core.testing.FailureDiagnostics
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SystemApkInstallerTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    @get:Rule
    val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Records which sessions were created and which finished, with how. */
    private class Sessions : PackageInstaller.SessionCallback() {
        val created = mutableListOf<Int>()
        val finished = mutableListOf<Pair<Int, Boolean>>()

        override fun onCreated(sessionId: Int) {
            created += sessionId
        }

        override fun onFinished(
            sessionId: Int,
            success: Boolean,
        ) {
            finished += sessionId to success
        }

        override fun onBadgingChanged(sessionId: Int) = Unit

        override fun onActiveChanged(
            sessionId: Int,
            active: Boolean,
        ) = Unit

        override fun onProgressChanged(
            sessionId: Int,
            progress: Float,
        ) = Unit
    }

    private fun watchSessions(): Sessions {
        val sessions = Sessions()
        context.packageManager.packageInstaller.registerSessionCallback(sessions, Handler(Looper.getMainLooper()))
        return sessions
    }

    private fun install(file: File) {
        SystemApkInstaller(context).install(file)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun apk(): File = folder.newFile("app.apk").apply { writeText("fake apk") }

    private fun TestScope.collectOutcomes(): List<InstallOutcome> {
        val outcomes = mutableListOf<InstallOutcome>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            InstallResults.outcomes.collect { outcomes += it }
        }
        return outcomes
    }

    private fun assertOneCommittedSession(sessions: Sessions) {
        assertEquals(1, sessions.created.size)
        assertEquals(listOf(sessions.created.single() to true), sessions.finished)
    }

    @Test
    fun `creates one session and commits it`() {
        val sessions = watchSessions()
        install(apk())
        assertOneCommittedSession(sessions)
    }

    @Test
    @Config(sdk = [29])
    fun `commits on Android 10 too`() {
        val sessions = watchSessions()
        install(apk())
        assertOneCommittedSession(sessions)
    }

    @Test
    fun `reports a failure when the file cannot be read`() =
        runTest {
            val outcomes = collectOutcomes()
            install(File(folder.root, "missing.apk"))
            assertIs<InstallOutcome.Failed>(outcomes.single())
        }
}
