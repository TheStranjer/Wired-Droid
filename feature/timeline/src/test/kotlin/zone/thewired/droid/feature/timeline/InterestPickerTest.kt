package zone.thewired.droid.feature.timeline

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.TimelineKind
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class InterestPickerTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val session = FakeAccountSession(SampleData.accountKey())
    private val state = MutableStateFlow(TimelineUiState(kind = TimelineKind.Connected))
    private val errors = mutableListOf<SessionError>()
    private var followed = 0

    private fun TestScope.newPicker(account: AccountSession? = session) =
        InterestPicker(
            state = state,
            session = CompletableDeferred<AccountSession?>(value = account),
            scope = backgroundScope,
            debug = { diagnostics.log.log(LogLevel.Debug, "InterestPickerTest", it) },
            onFollowed = { followed++ },
            onError = { errors += it },
        )

    /** A picker offered to a reader who follows no tags, with `t1` and `t2` trending. */
    private fun TestScope.offeredPicker(): InterestPicker {
        session.discovery.followedTags = { Outcome.Success(emptyList()) }
        session.discovery.trendingTags = { Outcome.Success(listOf("t1", "t2")) }
        val picker = newPicker()
        picker.offer()
        runCurrent()
        return picker
    }

    private fun followCalls(): List<String> = session.discovery.calls.filter { it.startsWith("followTag ") }

    @Test
    fun `offers at most twelve trending tags to a reader who follows none`() =
        runTest {
            session.discovery.followedTags = { Outcome.Success(emptyList()) }
            session.discovery.trendingTags = { Outcome.Success((1..15).map { "t$it" }) }
            newPicker().offer()
            runCurrent()
            assertEquals(InterestPickerState(tags = (1..12).map { "t$it" }), state.value.interests)
        }

    @Test
    fun `offers only once`() =
        runTest {
            val picker = offeredPicker()
            picker.offer()
            runCurrent()
            assertEquals(1, session.discovery.calls.count { it == "followedTags" })
        }

    @Test
    fun `offers nothing to a reader who follows tags`() =
        runTest {
            session.discovery.followedTags = { Outcome.Success(listOf("lain")) }
            newPicker().offer()
            runCurrent()
            assertNull(state.value.interests)
            assertEquals(listOf("followedTags"), session.discovery.calls)
        }

    @Test
    fun `offers nothing when the followed tags are unknown`() =
        runTest {
            session.discovery.followedTags = { Outcome.Failure(SessionError.NotFound) }
            newPicker().offer()
            runCurrent()
            assertNull(state.value.interests)
        }

    @Test
    fun `offers nothing without a session`() =
        runTest {
            newPicker(account = null).offer()
            runCurrent()
            assertNull(state.value.interests)
        }

    @Test
    fun `offers nothing without trending tags`() =
        runTest {
            session.discovery.followedTags = { Outcome.Success(emptyList()) }
            session.discovery.trendingTags = { Outcome.Success(emptyList()) }
            newPicker().offer()
            runCurrent()
            assertNull(state.value.interests)
        }

    @Test
    fun `offers nothing when the trending tags fail`() =
        runTest {
            session.discovery.followedTags = { Outcome.Success(emptyList()) }
            session.discovery.trendingTags = { Outcome.Failure(SessionError.NotFound) }
            newPicker().offer()
            runCurrent()
            assertNull(state.value.interests)
        }

    @Test
    fun `picks and unpicks a tag`() =
        runTest {
            val picker = offeredPicker()
            picker.toggle("t1")
            assertEquals(setOf("t1"), state.value.interests?.chosen)
            picker.toggle("t1")
            assertEquals(emptySet(), state.value.interests?.chosen)
        }

    @Test
    fun `toggling without a picker does nothing`() =
        runTest {
            newPicker().toggle("t1")
            assertNull(state.value.interests)
        }

    @Test
    fun `follows each picked tag, hides the picker and reports it`() =
        runTest {
            val picker = offeredPicker()
            session.discovery.followTag = { Outcome.Success(Unit) }
            picker.toggle("t1")
            picker.toggle("t2")
            picker.follow()
            runCurrent()
            assertEquals(listOf("followTag t1", "followTag t2"), followCalls())
            assertNull(state.value.interests)
            assertEquals(1, followed)
            assertContains(diagnostics.log.entries.map { it.message }, "interests followed")
        }

    @Test
    fun `stops at the first tag that fails and keeps the picker`() =
        runTest {
            val picker = offeredPicker()
            session.discovery.followTag = { Outcome.Failure(SessionError.Network("offline")) }
            picker.toggle("t1")
            picker.toggle("t2")
            picker.follow()
            runCurrent()
            assertEquals(listOf("followTag t1"), followCalls())
            assertEquals(false, state.value.interests?.isFollowing)
            assertEquals(setOf("t1", "t2"), state.value.interests?.chosen)
            assertEquals(listOf<SessionError>(SessionError.Network("offline")), errors)
            assertEquals(0, followed)
        }

    @Test
    fun `following without a session counts as signed out`() =
        runTest {
            state.value = state.value.copy(interests = InterestPickerState(tags = listOf("t1"), chosen = setOf("t1")))
            newPicker(account = null).follow()
            runCurrent()
            assertEquals(listOf<SessionError>(SessionError.Unauthorized), errors)
        }

    @Test
    fun `follows nothing when nothing is picked or a follow is under way`() =
        runTest {
            val picker = newPicker()
            picker.follow()
            state.value = state.value.copy(interests = InterestPickerState(tags = listOf("t1")))
            picker.follow()
            val busy = InterestPickerState(tags = listOf("t1"), chosen = setOf("t1"), isFollowing = true)
            state.value = state.value.copy(interests = busy)
            picker.follow()
            runCurrent()
            assertEquals(emptyList(), followCalls())
            assertEquals(busy, state.value.interests)
        }

    @Test
    fun `skip hides the picker`() =
        runTest {
            val picker = offeredPicker()
            picker.skip()
            assertNull(state.value.interests)
        }
}
