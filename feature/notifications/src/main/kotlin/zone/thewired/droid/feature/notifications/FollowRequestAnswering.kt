package zone.thewired.droid.feature.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/**
 * Answers follow requests through the account's [session] and remembers the answers. It works in [scope],
 * gives [report] the failure to show and gives [note] each step for the log.
 */
internal class FollowRequestAnswering(
    private val session: suspend () -> AccountSession?,
    private val scope: CoroutineScope,
    private val report: (PostNavigationEvent) -> Unit,
    private val note: (String) -> Unit,
) {
    /** The follow requests answered, by the id of the account that asked. */
    private val answersState = MutableStateFlow<Map<String, FollowAnswer>>(emptyMap())

    /** The follow requests answered, by the id of the account that asked. */
    val answers: StateFlow<Map<String, FollowAnswer>> = answersState.asStateFlow()

    /**
     * Answers the follow request of [author] with [answer], showing it at once; if the server refuses, the request
     * waits again and the failure is reported. A request already answered here is left alone.
     */
    fun answer(
        author: Author,
        answer: FollowAnswer,
    ) {
        if (author.id in answersState.value) return
        answersState.update { it + (author.id to answer) }
        note("follow request answer requested (${answer.name})")
        scope.launch {
            when (val outcome = sendAnswer(accountId = author.id, answer = answer)) {
                is Outcome.Success -> {
                    note("follow request answered (${answer.name})")
                }

                is Outcome.Failure -> {
                    answersState.update { it - author.id }
                    note("follow request answer failed: ${outcome.error}")
                    report(PostNavigationEvent.ShowError(outcome.error))
                }
            }
        }
    }

    /** Sends [answer] to the follow request of [accountId]; without a session the account counts as signed out. */
    private suspend fun sendAnswer(
        accountId: String,
        answer: FollowAnswer,
    ): Outcome<Unit> {
        val current = session() ?: return Outcome.Failure(SessionError.Unauthorized)
        return when (answer) {
            FollowAnswer.Accepted -> current.notifications.authorizeFollowRequest(accountId)
            FollowAnswer.Rejected -> current.notifications.rejectFollowRequest(accountId)
        }
    }
}
