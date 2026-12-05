package zone.thewired.droid.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.ui.post.PostNavigationEvent

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "FollowRequestsViewModel"

/** Holds the accounts that wait for the answer of one account, built with its `storageKey`, and the answers given. */
@HiltViewModel(assistedFactory = FollowRequestsViewModel.Factory::class)
public class FollowRequestsViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the follow requests of the account whose key is [account]. */
            public fun create(account: String): FollowRequestsViewModel
        }

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<PostNavigationEvent>(Channel.BUFFERED)

        /** The session of the account, or null when the key does not parse or the session is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The answers given on this screen. */
        private val answering =
            FollowRequestAnswers(
                scope = viewModelScope,
                session = { sessionLookup.await() },
                log = log,
                send = { eventChannel.trySend(it) },
            )

        /** What the screen should do once: open a profile or show a failure. */
        public val events: Flow<PostNavigationEvent> = eventChannel.receiveAsFlow()

        /** The accounts that wait, page by page. */
        public val requests: Flow<PagingData<Author>> =
            sessionPager { cursor -> load(cursor) }.flow.cachedIn(viewModelScope)

        /** The answers so far, by the id of the account that asked. */
        public val answers: StateFlow<Map<String, FollowAnswer>> = answering.answers

        /** Answers the request of [author] with [answer]. */
        public fun answer(
            author: Author,
            answer: FollowAnswer,
        ) {
            answering.answer(author = author, answer = answer)
        }

        /** Opens the profile of [author]. */
        public fun onOpenAccount(author: Author) {
            eventChannel.trySend(PostNavigationEvent.OpenProfile(accountId = author.id))
        }

        /** One page of waiting accounts at [cursor]; without a session the account counts as signed out. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Author>> {
            debug("page requested (${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            return session.notifications.followRequests(cursor).also { outcome ->
                debug(
                    when (outcome) {
                        is Outcome.Success -> "page arrived: ${outcome.value.items.size} requests"
                        is Outcome.Failure -> "page failed: ${outcome.error}"
                    },
                )
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
