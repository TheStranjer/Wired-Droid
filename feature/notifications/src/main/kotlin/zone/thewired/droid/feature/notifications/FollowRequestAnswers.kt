package zone.thewired.droid.feature.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this class writes its log lines under. */
private const val LOG_TAG = "FollowRequestAnswers"

/**
 * The follow requests answered on one screen, shown at once and sent in [scope] through the [session]; a refusal
 * puts the request back and goes to [send] as an error.
 */
internal class FollowRequestAnswers(
    /** Where the answers are sent. */
    private val scope: CoroutineScope,
    /** The account's session, or null when it is gone. */
    private val session: suspend () -> AccountSession?,
    /** Receives the breadcrumbs. */
    private val log: LogSink,
    /** Takes the failures to show. */
    private val send: (PostNavigationEvent) -> Unit,
) {
    /** The answers so far, by the id of the account that asked. */
    private val state = MutableStateFlow<Map<String, FollowAnswer>>(emptyMap())

    /** The answers so far, by the id of the account that asked. */
    val answers: StateFlow<Map<String, FollowAnswer>> = state.asStateFlow()

    /** Answers the request of [author] with [answer], unless it was answered here already. */
    fun answer(
        author: Author,
        answer: FollowAnswer,
    ) {
        if (author.id in state.value) return
        state.update { it + (author.id to answer) }
        debug("follow request answer requested (${answer.name})")
        scope.launch {
            when (val outcome = sendAnswer(accountId = author.id, answer = answer)) {
                is Outcome.Success -> {
                    debug("follow request answered (${answer.name})")
                }

                is Outcome.Failure -> {
                    state.update { it - author.id }
                    debug("follow request answer failed: ${outcome.error}")
                    send(PostNavigationEvent.ShowError(outcome.error))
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

    /** Writes one step to the log. */
    private fun debug(message: String) {
        log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
    }
}
