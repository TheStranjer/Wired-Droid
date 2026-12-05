package zone.thewired.droid.feature.notifications

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.testing.FailureDiagnostics
import zone.thewired.droid.core.testing.FakeAccountSession
import zone.thewired.droid.core.testing.SampleData
import zone.thewired.droid.core.ui.post.PostNavigationEvent
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class FollowRequestAnswersTest {
    @get:Rule
    val diagnostics = FailureDiagnostics()

    private val session = FakeAccountSession(account = SampleData.accountKey())
    private val author = SampleData.author("9")
    private val sent = mutableListOf<PostNavigationEvent>()

    private fun TestScope.newAnswers(current: AccountSession? = session) =
        FollowRequestAnswers(
            scope = this,
            session = { current },
            log = diagnostics.log,
            send = { sent += it },
        )

    @Test
    fun `an answer shows at once and is sent`() =
        runTest {
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            val answers = newAnswers()
            answers.answer(author, FollowAnswer.Accepted)
            assertEquals(mapOf("9" to FollowAnswer.Accepted), answers.answers.value)
            runCurrent()
            assertEquals(mapOf("9" to FollowAnswer.Accepted), answers.answers.value)
            assertEquals(listOf("authorizeFollowRequest 9"), session.notifications.calls)
            assertEquals(emptyList(), sent)
        }

    @Test
    fun `a refusal puts the request back and sends the error`() =
        runTest {
            session.notifications.rejectFollowRequest = { Outcome.Failure(SessionError.NotFound) }
            val answers = newAnswers()
            answers.answer(author, FollowAnswer.Rejected)
            runCurrent()
            assertEquals(emptyMap(), answers.answers.value)
            assertEquals(listOf("rejectFollowRequest 9"), session.notifications.calls)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.NotFound)), sent)
        }

    @Test
    fun `without a session the answer fails as unauthorized`() =
        runTest {
            val answers = newAnswers(current = null)
            answers.answer(author, FollowAnswer.Accepted)
            runCurrent()
            assertEquals(emptyMap(), answers.answers.value)
            assertEquals(emptyList(), session.notifications.calls)
            assertEquals(listOf<PostNavigationEvent>(PostNavigationEvent.ShowError(SessionError.Unauthorized)), sent)
        }

    @Test
    fun `a second answer for the same account is ignored`() =
        runTest {
            session.notifications.authorizeFollowRequest = { Outcome.Success(Unit) }
            val answers = newAnswers()
            answers.answer(author, FollowAnswer.Accepted)
            answers.answer(author, FollowAnswer.Rejected)
            runCurrent()
            assertEquals(mapOf("9" to FollowAnswer.Accepted), answers.answers.value)
            assertEquals(listOf("authorizeFollowRequest 9"), session.notifications.calls)
        }
}
