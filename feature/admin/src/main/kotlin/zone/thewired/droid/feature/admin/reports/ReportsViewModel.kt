package zone.thewired.droid.feature.admin.reports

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
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ReportsViewModel"

/**
 * Holds the reports of an account's server, a page at a time, filtered by state; built with the account's
 * `storageKey`.
 */
@HiltViewModel(assistedFactory = ReportsViewModel.Factory::class)
public class ReportsViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the reports of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the reports of the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
            ): ReportsViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The filter as it is picked. */
        private val mutableFilter = MutableStateFlow<AdminReportState?>(AdminReportState.Open)

        /** Which reports show: those in this state, or every one when null. Open ones to start with. */
        public val filter: StateFlow<AdminReportState?> = mutableFilter.asStateFlow()

        /** The reports in [filter], page by page, newest first. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val reports: Flow<PagingData<AdminReport>> =
            mutableFilter
                .flatMapLatest { state -> sessionPager { cursor -> load(state = state, cursor = cursor) }.flow }
                .cachedIn(viewModelScope)

        /** Shows the reports in [state], or every report when null. */
        public fun selectFilter(state: AdminReportState?) {
            debug("filter selected: ${state?.name ?: "all"}")
            mutableFilter.value = state
        }

        /** One page of reports in [state] from [cursor]; without a session the account counts as signed out. */
        private suspend fun load(
            state: AdminReportState?,
            cursor: Cursor?,
        ): Outcome<Page<AdminReport>> {
            debug("reports page requested: ${state?.name ?: "all"}, ${cursor?.value ?: "start"}")
            val outcome =
                sessionLookup.await()?.run { admin.reports.reports(state = state, cursor = cursor) }
                    ?: Outcome.Failure(SessionError.Unauthorized)
            debug(describe(outcome))
            return outcome
        }

        /** The shape of a page's [outcome] for the log, without what the reports say. */
        private fun describe(outcome: Outcome<Page<AdminReport>>): String =
            when (outcome) {
                is Outcome.Success -> {
                    val next = if (outcome.value.next == null) "absent" else "present"
                    "reports page arrived: ${outcome.value.items.size}, next $next"
                }

                is Outcome.Failure -> {
                    "reports page failed: ${outcome.error}"
                }
            }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
