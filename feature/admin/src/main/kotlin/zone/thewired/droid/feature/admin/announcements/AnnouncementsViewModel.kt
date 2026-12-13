package zone.thewired.droid.feature.admin.announcements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "AnnouncementsViewModel"

/** Holds the announcements of an account's server, a page at a time, and deletes them. */
@HiltViewModel(assistedFactory = AnnouncementsViewModel.Factory::class)
public class AnnouncementsViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the announcements of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the announcements of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): AnnouncementsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** How many times the list has been asked to load again. */
        private val refreshes = MutableStateFlow(0)

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(AnnouncementsUiState())

        /** The busy flag and the last error. */
        public val state: StateFlow<AnnouncementsUiState> = mutableState.asStateFlow()

        /** The announcements, newest first, page by page; loads again after a delete. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val announcements: Flow<PagingData<AdminAnnouncement>> =
            refreshes
                .flatMapLatest { sessionPager { cursor -> load(cursor) }.flow }
                .cachedIn(viewModelScope)

        /** Deletes the announcement [id]. */
        public fun delete(id: String) {
            change(what = "delete announcement $id", onDone = {}) { delete(id) }
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /** One page of announcements from [cursor]; without a session the account counts as signed out. */
        private suspend fun load(cursor: Cursor?): Outcome<Page<AdminAnnouncement>> {
            debug("announcements page requested: ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.announcements.announcements(cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describe(outcome))
            return outcome
        }

        /** The shape of a page's [outcome] for the log; never what the announcements say. */
        private fun describe(outcome: Outcome<Page<AdminAnnouncement>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val next = if (outcome.value.next == null) "absent" else "present"
                    "announcements page arrived: ${outcome.value.items.size}, next $next"
                }

                is Outcome.Failure -> {
                    "announcements page failed: ${outcome.error}"
                }
            }

        /** Runs [request] on the server's announcements; [what] names it in the log; [onDone] runs once it succeeds. */
        private fun change(
            what: String,
            onDone: () -> Unit,
            request: suspend AdminAnnouncementsApi.() -> Outcome<Unit>,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        debug("$what done")
                        mutableState.update { it.copy(isBusy = false, error = null) }
                        refreshes.update { it + 1 }
                        onDone()
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's announcements; without a session the account counts as signed out. */
        private suspend fun call(request: suspend AdminAnnouncementsApi.() -> Outcome<Unit>): Outcome<Unit> =
            sessionLookup.await()?.run { admin.announcements.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
