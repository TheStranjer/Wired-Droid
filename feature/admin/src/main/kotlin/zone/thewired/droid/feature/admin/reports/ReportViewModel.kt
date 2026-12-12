package zone.thewired.droid.feature.admin.reports

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.protocol.admin.AdminReport
import zone.thewired.droid.core.protocol.admin.AdminReportState
import zone.thewired.droid.core.protocol.admin.AdminReportsApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The identifier of the assisted report id argument. */
private const val REPORT_ID = "reportId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ReportViewModel"

/** Holds one report of an account's server and carries out what a moderator does to it. */
@HiltViewModel(assistedFactory = ReportViewModel.Factory::class)
public class ReportViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        /** The server's id of the report this view model holds. */
        @Assisted(REPORT_ID) private val reportId: String,
        sessions: SessionProvider,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for one report of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the report [reportId] on the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(REPORT_ID) reportId: String,
            ): ReportViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(ReportUiState())

        /** The report and what is going on with it. */
        public val state: StateFlow<ReportUiState> = mutableState.asStateFlow()

        /** The note being written. */
        public val noteDraft: TextFieldState = TextFieldState()

        init {
            reload()
        }

        /** Loads the report again. */
        public fun reload() {
            debug("report load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { report(reportId) }) {
                    is Outcome.Success -> {
                        val report = outcome.value
                        val counts = "${report.posts.size} posts, ${report.notes.size} notes"
                        debug("report arrived: ${report.state.name}, $counts")
                        mutableState.update { it.copy(report = report, isLoading = false, error = null) }
                    }

                    is Outcome.Failure -> {
                        debug("report load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Moves the report to [state]: resolve, close or reopen. */
        public fun setState(state: AdminReportState) {
            change(what = "state ${state.name}") { setState(id = reportId, state = state) }
        }

        /** Makes the signed-in moderator the report's assignee. */
        public fun assignToSelf() {
            change(what = "assign") { assignToSelf(reportId) }
        }

        /** Takes the report's assignee away. */
        public fun unassign() {
            change(what = "unassign") { unassign(reportId) }
        }

        /** Adds the note in [noteDraft], and clears the draft once it is saved; a blank draft does nothing. */
        public fun addNote() {
            val text = noteDraft.text.toString().trim()
            if (text.isBlank()) return
            change(what = "add note", onDone = { noteDraft.clearText() }) { addNote(id = reportId, content = text) }
        }

        /** Deletes the note [noteId]. */
        public fun deleteNote(noteId: String) {
            change(what = "delete note") { deleteNote(reportId = reportId, noteId = noteId) }
        }

        /** Forgets the last error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(error = null) }
        }

        /** Runs [request] on the server; [what] names it in the log; [onDone] runs after it succeeded. */
        private fun change(
            what: String,
            onDone: () -> Unit = {},
            request: suspend AdminReportsApi.() -> Outcome<AdminReport>,
        ) {
            if (mutableState.value.isBusy) return
            debug("$what requested")
            mutableState.update { it.copy(isBusy = true) }
            viewModelScope.launch {
                when (val outcome = call(request)) {
                    is Outcome.Success -> {
                        debug("$what done: ${outcome.value.state.name}")
                        mutableState.update { it.copy(report = outcome.value, isBusy = false, error = null) }
                        onDone()
                    }

                    is Outcome.Failure -> {
                        debug("$what failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's reports; without a session the account counts as signed out. */
        private suspend fun <T> call(request: suspend AdminReportsApi.() -> Outcome<T>): Outcome<T> =
            sessionLookup.await()?.run { admin.reports.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
