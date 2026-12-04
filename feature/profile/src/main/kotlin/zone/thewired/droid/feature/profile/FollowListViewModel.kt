package zone.thewired.droid.feature.profile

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
import kotlinx.coroutines.flow.Flow
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** How many accounts a page of the list asks for. */
private const val PAGE_SIZE = 40

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "FollowListViewModel"

/**
 * Pages the followers or the follows ([kind]) of the account [accountId], read as the account whose
 * `storageKey` is [account].
 */
@HiltViewModel(assistedFactory = FollowListViewModel.Factory::class)
public class FollowListViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("accountId") private val accountId: String,
        @Assisted private val kind: FollowListKind,
        sessions: SessionProvider,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for one list; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The [kind] list of [accountId], read as the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("accountId") accountId: String,
                kind: FollowListKind,
            ): FollowListViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The accounts on the list, page by page. */
        public val accounts: Flow<PagingData<Author>> =
            sessionPager(pageSize = PAGE_SIZE) { cursor -> load(cursor) }.flow.cachedIn(viewModelScope)

        /** One page of the list at [cursor]; without a session the account counts as signed out. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Author>> {
            debug("page requested (${kind.name.lowercase()}, ${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            val outcome =
                when (kind) {
                    FollowListKind.Followers -> session.profiles.followers(accountId, cursor)
                    FollowListKind.Following -> session.profiles.following(accountId, cursor)
                }
            debug(pageNote(outcome))
            return outcome
        }

        /** Writes one step of this view model to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
