package zone.thewired.droid.core.data.timeline

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks where the choice of each account is kept, and when the server is asked. */
@RunWith(AndroidJUnit4::class)
class DefaultTimelinesTest {
    /** Prints the breadcrumbs when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** Holds the file of the choices. */
    @get:Rule
    val folder = TemporaryFolder()

    /** The account under test. */
    private val key = SampleData.accountKey()

    /** A second account on the same server. */
    private val other = key.copy(userId = "2")

    /** A session of [key] whose server has a settings store that accepts writes. */
    private val session =
        FakeAccountSession(key, Capabilities(setOf(Capability.SettingsStore))).apply {
            settingsStore.write = { _, _ -> Outcome.Success(Unit) }
        }

    @Test
    fun `an account with no choice opens on home`() =
        runTest {
            assertEquals(DefaultTimeline.Home, timelines().observe(key).first())
        }

    @Test
    fun `a choice is kept per account`() =
        runTest {
            val timelines = timelines()
            timelines.set(key, DefaultTimeline.Connected)
            timelines.set(other, DefaultTimeline.Trending)
            assertEquals(DefaultTimeline.Connected, timelines.observe(key).first())
            assertEquals(DefaultTimeline.Trending, timelines.observe(other).first())
        }

    @Test
    fun `setting a choice writes only its key to the wired settings`() =
        runTest {
            timelines().set(key, DefaultTimeline.Local)
            assertEquals(listOf("""write wired {"default_timeline":"local"}"""), session.settingsStore.calls)
        }

    @Test
    fun `without a settings store the choice stays on the phone`() =
        runTest {
            val plain = FakeAccountSession(key)
            val timelines = timelines { plain }
            timelines.set(key, DefaultTimeline.Federated)
            assertEquals(emptyList<String>(), plain.settingsStore.calls)
            assertEquals(DefaultTimeline.Federated, timelines.observe(key).first())
        }

    @Test
    fun `a failed write keeps the choice on the phone`() =
        runTest {
            session.settingsStore.write = { _, _ -> Outcome.Failure(SessionError.NotFound) }
            val timelines = timelines()
            timelines.set(key, DefaultTimeline.Local)
            assertEquals(DefaultTimeline.Local, timelines.observe(key).first())
        }

    @Test
    fun `sync takes the server's choice`() =
        runTest {
            session.settingsStore.read = { Outcome.Success("""{"default_timeline":"connected","theme":"wired"}""") }
            val timelines = timelines()
            timelines.sync(key)
            assertEquals(listOf("read wired"), session.settingsStore.calls)
            assertEquals(DefaultTimeline.Connected, timelines.observe(key).first())
        }

    @Test
    fun `sync ignores a missing, unknown or broken choice`() =
        runTest {
            val timelines = timelines()
            timelines.set(key, DefaultTimeline.Local)
            val documents =
                listOf(
                    null,
                    "{}",
                    """{"default_timeline":"bookmarks"}""",
                    """{"default_timeline":null}""",
                    """{"default_timeline":{}}""",
                    "[]",
                    "not json",
                )
            documents.forEach { document ->
                session.settingsStore.read = { Outcome.Success(document) }
                timelines.sync(key)
                assertEquals(DefaultTimeline.Local, timelines.observe(key).first(), "after ${document.orEmpty()}")
            }
        }

    @Test
    fun `sync without a session or a settings store reads nothing`() =
        runTest {
            val plain = FakeAccountSession(other)
            val timelines = timelines { account -> plain.takeIf { account == other } }
            timelines.sync(key)
            timelines.sync(other)
            assertEquals(emptyList<String>(), plain.settingsStore.calls)
            assertEquals(DefaultTimeline.Home, timelines.observe(other).first())
        }

    @Test
    fun `a failed read keeps the local choice`() =
        runTest {
            session.settingsStore.read = { Outcome.Failure(SessionError.NotFound) }
            val timelines = timelines()
            timelines.set(key, DefaultTimeline.Trending)
            timelines.sync(key)
            assertEquals(DefaultTimeline.Trending, timelines.observe(key).first())
        }

    @Test
    fun `the module builds the store`() =
        runTest {
            val timelines =
                DefaultTimelinesModule.defaultTimelines(
                    context = ApplicationProvider.getApplicationContext<Context>(),
                    sessions = SessionProvider { null },
                    log = diagnostics.log,
                )
            timelines.set(key, DefaultTimeline.Connected)
            assertEquals(DefaultTimeline.Connected, timelines.observe(key).first())
        }

    /** The choices kept in a file of this test, asking [sessions] for the accounts' sessions. */
    private fun TestScope.timelines(sessions: (AccountKey) -> FakeAccountSession? = { session }): DefaultTimelines =
        DataStoreDefaultTimelines(
            dataStore =
                PreferenceDataStoreFactory.create(scope = backgroundScope) {
                    File(folder.root, "default-timelines.preferences_pb")
                },
            sessions = SessionProvider { sessions(it) },
            log = diagnostics.log,
        )
}
