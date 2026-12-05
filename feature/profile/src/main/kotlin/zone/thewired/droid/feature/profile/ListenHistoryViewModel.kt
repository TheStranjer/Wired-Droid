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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.datastore.AppSettingsRepository
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.Scrobble
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ListenHistoryViewModel"

/** How long the setting stays hot after the last collector leaves, so a rotation does not reload it. */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Holds every listen of the account [accountId], newest first, page by page, read as the account whose
 * `storageKey` is [account]. Paging starts when the screen collects [listens]; [sourceShown] follows the
 * reader's settings.
 */
@HiltViewModel(assistedFactory = ListenHistoryViewModel.Factory::class)
public class ListenHistoryViewModel
    @AssistedInject
    constructor(
        /** The `storageKey` of the account that looks. */
        @Assisted("account") account: String,
        /** The server's id for the profile's owner. */
        @Assisted("accountId") private val accountId: String,
        /** Opens the session of the account. */
        sessions: SessionProvider,
        /** Receives the breadcrumbs. */
        private val log: LogSink,
        /** The reader's settings. */
        appSettings: AppSettingsRepository,
    ) : ViewModel() {
        /** Builds a view model for an account and a profile; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the listens of [accountId], read as the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("accountId") accountId: String,
            ): ListenHistoryViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** Whether rows name the app each listen was played in. */
        public val sourceShown: StateFlow<Boolean> =
            appSettings.settings
                .map { it.isListenSourceShown }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(stopTimeoutMillis = STOP_TIMEOUT_MILLIS),
                    initialValue = true,
                )

        /** The listens, newest first, page by page; a failed page arrives as a load error. */
        public val listens: Flow<PagingData<Scrobble>> =
            sessionPager { cursor -> load(cursor) }.flow.cachedIn(viewModelScope)

        /** The page of listens that starts at [cursor]; without a session the account counts as signed out. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<Scrobble>> {
            debug("page requested (${if (cursor == null) "first" else "next"})")
            val session = sessionLookup.await()
            if (session == null) {
                debug("no session for the account")
                return Outcome.Failure(SessionError.Unauthorized)
            }
            return session.scrobbles
                .scrobbles(accountId = accountId, cursor = cursor)
                .also { debug(listenPageNote(it)) }
        }

        /** The log line that says what a request for a page of listens gave. */
        private fun listenPageNote(outcome: Outcome<Page<Scrobble>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val cursorText = if (outcome.value.next == null) "absent" else "present"
                    "page arrived: ${outcome.value.items.size} listens, next cursor $cursorText"
                }

                is Outcome.Failure -> {
                    "page failed: ${outcome.error}"
                }
            }

        /** Writes one step of this view model to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
