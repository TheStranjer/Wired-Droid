package zone.thewired.droid.core.data.listens

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.listens.ListenDoubles.draft
import zone.thewired.droid.core.data.listens.ListenDoubles.listen
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.Capabilities
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.ScrobbleDraft
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class ListenDeliveryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val a = SampleData.accountKey()
    private val b = a.copy(userId = "2")
    private val sessions = mutableMapOf<AccountKey, FakeAccountSession>()
    private val both = setOf(a.storageKey, b.storageKey)

    private fun TestScope.openQueue(): ListenQueue =
        DataStoreListenQueue(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(folder.root, "listens.preferences_pb")
            },
        )

    private fun delivery(queue: ListenQueue) =
        ListenDelivery(queue = queue, sessions = SessionProvider { key -> sessions[key] }, log = diagnostics.log)

    private fun signIn(
        key: AccountKey,
        error: SessionError? = null,
    ): FakeAccountSession {
        val session = FakeAccountSession(key, Capabilities(setOf(Capability.Scrobbles)))
        session.scrobbles.scrobble = { answer(error) }
        sessions[key] = session
        return session
    }

    private fun answer(error: SessionError?): Outcome<Scrobble> =
        if (error == null) Outcome.Success(SampleData.scrobble()) else Outcome.Failure(error)

    /** Submits a confirmed listen for [account] to [queue] and checks it is gone after [calls] posts. */
    private suspend fun assertDropped(
        queue: ListenQueue,
        account: String,
        session: FakeAccountSession? = null,
        calls: Int = 0,
    ) {
        val delivery = delivery(queue)
        delivery.submit(listen(accounts = setOf(account), isConfirmed = true))
        delivery.flush()
        assertEquals(emptyList(), queue.listens.first())
        assertEquals(calls, session?.run { scrobbles.calls.size } ?: 0)
    }

    @Test
    fun `drops an account it cannot parse`() =
        runTest {
            assertDropped(openQueue(), account = "junk")
        }

    @Test
    fun `drops an account with no session`() =
        runTest {
            assertDropped(openQueue(), account = a.storageKey)
        }

    @Test
    fun `drops an account that cannot take listens`() =
        runTest {
            val session = FakeAccountSession(a)
            sessions[a] = session
            assertDropped(openQueue(), account = a.storageKey, session = session)
        }

    @Test
    fun `drops an account that refuses the credentials`() =
        runTest {
            val session = signIn(a, error = SessionError.Unauthorized)
            assertDropped(queue = openQueue(), account = a.storageKey, session = session, calls = 1)
        }

    @Test
    fun `drops an account that is forbidden`() =
        runTest {
            val session = signIn(a, error = SessionError.Forbidden)
            assertDropped(queue = openQueue(), account = a.storageKey, session = session, calls = 1)
        }

    @Test
    fun `drops an account whose server cannot find it`() =
        runTest {
            val session = signIn(a, error = SessionError.NotFound)
            assertDropped(queue = openQueue(), account = a.storageKey, session = session, calls = 1)
        }

    @Test
    fun `drops an account whose server cannot do it`() =
        runTest {
            val session = signIn(a, error = SessionError.Unsupported(capability = null))
            assertDropped(queue = openQueue(), account = a.storageKey, session = session, calls = 1)
        }

    @Test
    fun `drops an account that rejects the listen`() =
        runTest {
            val session = signIn(a, error = SessionError.Server(422, ""))
            assertDropped(queue = openQueue(), account = a.storageKey, session = session, calls = 1)
        }

    @Test
    fun `retries rate limits and server errors`() =
        runTest {
            val limited = signIn(a, error = SessionError.RateLimited(null))
            val broken = signIn(b, error = SessionError.Server(503, ""))
            val queue = openQueue()
            delivery(queue).submit(listen(accounts = both, isConfirmed = true))
            assertEquals(listOf(both), queue.listens.first().map { it.accounts })
            assertEquals(listOf("scrobble Duvet"), limited.scrobbles.calls)
            assertEquals(listOf("scrobble Duvet"), broken.scrobbles.calls)
        }

    @Test
    fun `logs what became of each account at its level`() =
        runTest {
            val _ = signIn(a)
            val _ = signIn(b, error = SessionError.RateLimited(null))
            val gone = a.copy(userId = "3")
            val accounts = both + gone.storageKey
            delivery(openQueue()).submit(listen(accounts = accounts, isConfirmed = true))
            val steps = diagnostics.log.entries.map { "${it.level} ${it.message.substringBefore(' ')}" }
            assertEquals(listOf("Debug flush:", "Info kept", "Info posted", "Warn dropped"), steps.sorted())
        }

    @Test
    fun `posts the draft as queued`() =
        runTest {
            var got: ScrobbleDraft? = null
            signIn(a).scrobbles.scrobble = { sent ->
                got = sent
                answer(null)
            }
            delivery(openQueue()).submit(listen(isConfirmed = true))
            assertEquals(draft, got)
        }

    /** The source posted for [a], whose server also has [extra], when the accounts [namedFor] send the name. */
    private suspend fun postedSource(
        queue: ListenQueue,
        namedFor: Set<String>,
        extra: Set<Capability> = emptySet(),
    ): String? {
        var got: ScrobbleDraft? = null
        val session = FakeAccountSession(a, Capabilities(extra + Capability.Scrobbles))
        session.scrobbles.scrobble = { sent ->
            got = sent
            answer(null)
        }
        sessions[a] = session
        val named = listen(isConfirmed = true).copy(draft = draft.copy(source = "Spotify"), namedFor = namedFor)
        delivery(queue).submit(named)
        return got?.source
    }

    @Test
    fun `posts the source for an account that sends it to a server that keeps it`() =
        runTest {
            val keeps = setOf(Capability.ScrobbleSource)
            assertEquals("Spotify", postedSource(queue = openQueue(), namedFor = setOf(a.storageKey), extra = keeps))
        }

    @Test
    fun `leaves the source out for a server that does not keep it`() =
        runTest {
            assertEquals("", postedSource(queue = openQueue(), namedFor = setOf(a.storageKey)))
        }

    @Test
    fun `leaves the source out for an account that does not send it`() =
        runTest {
            val keeps = setOf(Capability.ScrobbleSource)
            assertEquals("", postedSource(queue = openQueue(), namedFor = setOf(b.storageKey), extra = keeps))
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `two flushes at once post a listen once`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val session = signIn(a)
            session.scrobbles.scrobble = {
                gate.await()
                answer(null)
            }
            val queue = openQueue()
            queue.add(listen(isConfirmed = true))
            val delivery = delivery(queue)
            val first = launch { delivery.flush() }
            val second = launch { delivery.flush() }
            runCurrent()
            gate.complete(Unit)
            first.join()
            second.join()
            assertEquals(listOf("scrobble Duvet"), session.scrobbles.calls)
        }
}
