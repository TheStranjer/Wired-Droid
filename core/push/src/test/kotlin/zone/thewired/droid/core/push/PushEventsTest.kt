package zone.thewired.droid.core.push

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.PushNotice
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.push.PushTestDoubles.Harness
import zone.thewired.droid.core.testing.FailureDiagnostics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The endpoint the tests subscribe. */
private const val URL = "https://push.example/1"

@OptIn(ExperimentalCoroutinesApi::class)
class PushEventsTest {
    /** Prints what was going on when a test fails. */
    @get:Rule
    val diagnostics = FailureDiagnostics()

    /** The notices the notifier was asked to show. */
    private val shown = mutableListOf<PushNotice>()

    /** A harness with one account, and events over it. */
    private inner class Setup(
        test: TestScope,
    ) {
        val harness = Harness(test, diagnostics.log)
        val account = harness.addAccount("1")
        val instance = account.key.storageKey
        val push = harness.sessions.getValue(account.key).push
        val events =
            PushEvents(
                registrar = harness.registrar,
                sessions = SessionProvider { key -> harness.sessions[key] },
                notifier = { notice -> shown += notice },
                scope = test.backgroundScope,
                log = diagnostics.log,
            )
        val status get() = harness.registrar.status.value
    }

    private val notice = PushNotice(notificationId = "1", type = "mention", title = "t", body = "b")

    @Test
    fun `a new endpoint with keys is subscribed`() =
        runTest {
            val setup = Setup(this)
            setup.push.subscribe = { Outcome.Success(Unit) }

            setup.events.onNewEndpoint(url = URL, publicKey = "key", authSecret = "secret", instance = setup.instance)
            runCurrent()

            assertEquals(listOf("subscribe $URL"), setup.push.calls)
            assertEquals(PushStatus.Off, setup.status)
        }

    @Test
    fun `a new endpoint without keys marks push failed and subscribes nothing`() =
        runTest {
            val setup = Setup(this)

            setup.events.onNewEndpoint(url = URL, publicKey = null, authSecret = "secret", instance = setup.instance)
            setup.events.onNewEndpoint(url = URL, publicKey = "key", authSecret = null, instance = setup.instance)
            runCurrent()

            assertEquals(PushStatus.Failed("no keys"), setup.status)
            assertTrue(setup.push.calls.isEmpty())
        }

    @Test
    fun `a failed subscribe marks push failed`() =
        runTest {
            val setup = Setup(this)
            setup.push.subscribe = { Outcome.Failure(SessionError.Unauthorized) }

            setup.events.onNewEndpoint(url = URL, publicKey = "key", authSecret = "secret", instance = setup.instance)
            runCurrent()

            assertEquals(PushStatus.Failed(SessionError.Unauthorized.toString()), setup.status)
        }

    @Test
    fun `a message that decodes is shown once`() =
        runTest {
            val setup = Setup(this)
            setup.push.decode = { notice }

            setup.events.onMessage("payload".encodeToByteArray(), setup.instance)
            runCurrent()

            assertEquals(listOf(notice), shown)
            assertEquals(listOf("decode payload"), setup.push.calls)
        }

    @Test
    fun `a message that does not decode shows nothing`() =
        runTest {
            val setup = Setup(this)

            setup.events.onMessage("payload".encodeToByteArray(), setup.instance)
            runCurrent()

            assertTrue(shown.isEmpty())
        }

    @Test
    fun `a registration failure marks push failed`() =
        runTest {
            val setup = Setup(this)

            setup.events.onRegistrationFailed("NETWORK", setup.instance)
            runCurrent()

            assertEquals(PushStatus.Failed("NETWORK"), setup.status)
        }

    @Test
    fun `unregistered unsubscribes the account`() =
        runTest {
            val setup = Setup(this)
            setup.push.unsubscribe = { Outcome.Success(Unit) }

            setup.events.onUnregistered(setup.instance)
            runCurrent()

            assertEquals(listOf("unsubscribe"), setup.push.calls)
        }

    @Test
    fun `an instance that is not a storage key does nothing`() =
        runTest {
            val setup = Setup(this)

            setup.events.onNewEndpoint(url = URL, publicKey = "key", authSecret = "secret", instance = "garbage")
            setup.events.onMessage("payload".encodeToByteArray(), "garbage")
            setup.events.onUnregistered("garbage")
            setup.events.onNewEndpoint(url = URL, publicKey = null, authSecret = null, instance = "garbage")
            runCurrent()

            assertTrue(setup.push.calls.isEmpty())
            assertTrue(shown.isEmpty())
            assertEquals(PushStatus.Off, setup.status)
        }

    @Test
    fun `an unknown account does nothing`() =
        runTest {
            val setup = Setup(this)
            val unknown = PushTestDoubles.account("2").key.storageKey

            setup.events.onNewEndpoint(url = URL, publicKey = "key", authSecret = "secret", instance = unknown)
            setup.events.onMessage("payload".encodeToByteArray(), unknown)
            setup.events.onUnregistered(unknown)
            runCurrent()

            assertTrue(setup.push.calls.isEmpty())
            assertTrue(shown.isEmpty())
            assertEquals(PushStatus.Off, setup.status)
        }
}
