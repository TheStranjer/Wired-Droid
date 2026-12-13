package zone.thewired.droid.core.data.connected

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.TestDoubles
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.protocol.session.ConnectedConsent
import zone.thewired.droid.core.protocol.session.ConnectedPreferences
import zone.thewired.droid.core.protocol.session.ConnectedPreferencesChange
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.session.FakeDiscoveryApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tests what [ConnectedPreferencesRepository] keeps for each account. */
class ConnectedPreferencesRepositoryTest {
    /** Prints the breadcrumbs of a failed test. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The first signed-in account. */
    private val first = TestDoubles.account("1").key

    /** The second signed-in account. */
    private val second = TestDoubles.account("2").key

    /** The session of each account. */
    private val sessions = listOf(first, second).associateWith { FakeAccountSession(it) }

    /** Preferences as a server answers them. */
    private val answered =
        ConnectedPreferences(
            consent = ConnectedConsent.Learning,
            isLanguageFilterOn = true,
            languages = listOf("en", "ja"),
        )

    @Test
    fun `nothing is known before a refresh`() =
        runTest {
            val repository = repository()

            assertNull(repository.preferences(first).first())
            assertNull(repository.cached(first))
        }

    @Test
    fun `a refresh keeps what the server answered`() =
        runTest {
            discovery(first).connectedPreferences = { Outcome.Success(answered) }
            val repository = repository()

            assertEquals(Outcome.Success(answered), repository.refresh(first))
            assertEquals(answered, repository.preferences(first).first())
            assertEquals(answered, repository.cached(first))
        }

    @Test
    fun `a failed refresh keeps what was known`() =
        runTest {
            discovery(first).connectedPreferences = { Outcome.Success(answered) }
            val repository = repository()
            val _ = repository.refresh(first)
            val failure = Outcome.Failure(SessionError.NotFound)
            discovery(first).connectedPreferences = { failure }

            assertEquals(failure, repository.refresh(first))
            assertEquals(answered, repository.cached(first))
        }

    @Test
    fun `a save keeps what the server kept`() =
        runTest {
            discovery(first).saveConnectedPreferences = { change ->
                Outcome.Success(answered.copy(consent = change.consent))
            }
            val repository = repository()

            val _ = repository.save(first, ConnectedPreferencesChange(consent = ConnectedConsent.Device))

            assertEquals(ConnectedConsent.Device, repository.cached(first)?.consent)
            assertEquals(listOf("saveConnectedPreferences"), discovery(first).calls)
        }

    @Test
    fun `the breadcrumbs name only the consent and counts`() =
        runTest {
            val unchosen = answered.copy(consent = null)
            discovery(first).saveConnectedPreferences = { Outcome.Success(unchosen) }
            val lines = mutableListOf<String>()
            val repository = repository(LogSink { _, _, message -> lines += message })

            val _ = repository.save(first, ConnectedPreferencesChange(languages = listOf("en", "ja")))

            assertEquals(
                listOf(
                    "save requested: consent unchanged, filter unchanged, languages 2",
                    "save arrived: consent unchosen",
                ),
                lines,
            )
        }

    @Test
    fun `each account keeps its own preferences`() =
        runTest {
            val other = answered.copy(consent = ConnectedConsent.Off)
            discovery(first).connectedPreferences = { Outcome.Success(answered) }
            discovery(second).connectedPreferences = { Outcome.Success(other) }
            val repository = repository()

            val _ = repository.refresh(first)
            val _ = repository.refresh(second)

            assertEquals(answered, repository.cached(first))
            assertEquals(other, repository.cached(second))
        }

    @Test
    fun `without a session the account counts as signed out`() =
        runTest {
            val repository = ConnectedPreferencesRepository(SessionProvider { null }, diagnostics.log)
            val signedOut = Outcome.Failure(SessionError.Unauthorized)

            assertEquals(signedOut, repository.refresh(first))
            assertEquals(signedOut, repository.save(first, ConnectedPreferencesChange()))
            assertNull(repository.cached(first))
        }

    @Test
    fun `postponing is remembered per account`() =
        runTest {
            val repository = repository()
            assertFalse(repository.isPostponed(first).first())

            repository.postpone(first)

            assertTrue(repository.isPostponed(first).first())
            assertFalse(repository.isPostponed(second).first())
        }

    /** The repository under test, over [sessions], writing its breadcrumbs to [log]. */
    private fun repository(log: LogSink = diagnostics.log): ConnectedPreferencesRepository =
        ConnectedPreferencesRepository(SessionProvider { sessions[it] }, log)

    /** The fake discovery calls of [account]. */
    private fun discovery(account: AccountKey): FakeDiscoveryApi =
        sessions[account]?.discovery ?: error("no session for ${account.server.origin}")
}
