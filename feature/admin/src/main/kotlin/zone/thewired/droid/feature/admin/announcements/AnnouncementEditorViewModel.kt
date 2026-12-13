package zone.thewired.droid.feature.admin.announcements

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import zone.thewired.droid.core.protocol.admin.AdminAnnouncement
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementDraft
import zone.thewired.droid.core.protocol.admin.AdminAnnouncementsApi
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import java.time.ZoneId
import kotlin.time.Instant

/** The identifier of the assisted account argument. */
private const val ACCOUNT = "account"

/** The identifier of the assisted announcement id argument. */
private const val ANNOUNCEMENT_ID = "announcementId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "AnnouncementEditorViewModel"

/** What checking the editor's fields answers. */
private sealed interface EditorCheck {
    /** The fields make the announcement [draft]. */
    data class Ready(
        /** What to send to the server. */
        val draft: AdminAnnouncementDraft,
    ) : EditorCheck

    /** The fields cannot be sent because of [problem]. */
    data class Wrong(
        /** What is wrong with them. */
        val problem: AnnouncementProblem,
    ) : EditorCheck
}

/** Writes a new announcement, or edits the one [announcementId], for the server of an account. */
@HiltViewModel(assistedFactory = AnnouncementEditorViewModel.Factory::class)
public class AnnouncementEditorViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        /** The id of the announcement being edited, or null for a new one. */
        @Assisted(ANNOUNCEMENT_ID) private val announcementId: String?,
        sessions: SessionProvider,
        /** The time zone the typed times are in. */
        private val zone: ZoneId,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for the announcement editor of an account's server; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The editor of [announcementId] (null: a new one) on the server of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(ANNOUNCEMENT_ID) announcementId: String?,
            ): AnnouncementEditorViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { sessions.sessionFor(account) }

        /** The state as it changes. */
        private val mutableState = MutableStateFlow(AnnouncementEditorUiState())

        /** The text. */
        public val text: TextFieldState = TextFieldState()

        /** The start time as typed; empty for now. */
        public val starts: TextFieldState = TextFieldState()

        /** The end time as typed; empty for never. */
        public val ends: TextFieldState = TextFieldState()

        /** The switch, the busy flag and what went wrong. */
        public val state: StateFlow<AnnouncementEditorUiState> = mutableState.asStateFlow()

        /** Whether this edits an existing announcement rather than writing a new one. */
        public val isEditing: Boolean = announcementId != null

        init {
            if (announcementId != null) load(announcementId)
        }

        /** Loads the announcement again (after a failed load). */
        public fun reload() {
            announcementId?.let { load(it) }
        }

        /** Sets the all-day switch. */
        public fun setAllDay(isAllDay: Boolean) {
            debug("all day set: $isAllDay")
            mutableState.update { it.copy(isAllDay = isAllDay) }
        }

        /** Checks the fields and saves the announcement. */
        public fun save() {
            if (mutableState.value.isBusy) return
            when (val check = draftOrProblem()) {
                is EditorCheck.Wrong -> {
                    debug("announcement not saved: ${check.problem}")
                    mutableState.update { it.copy(problem = check.problem) }
                }

                is EditorCheck.Ready -> {
                    send(check.draft)
                }
            }
        }

        /** Forgets the problem and the error. */
        public fun dismissError() {
            debug("error dismissed")
            mutableState.update { it.copy(problem = null, error = null) }
        }

        /** Loads the announcement [id] and fills the fields from it. */
        private fun load(id: String) {
            debug("announcement $id load requested")
            mutableState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                when (val outcome = call { announcement(id) }) {
                    is Outcome.Success -> {
                        val announcement = outcome.value
                        debug("announcement $id arrived")
                        text.setTextAndPlaceCursorAtEnd(announcement.text)
                        starts.setTextAndPlaceCursorAtEnd(announcement.startsAt?.timeLabel(zone).orEmpty())
                        ends.setTextAndPlaceCursorAtEnd(announcement.endsAt?.timeLabel(zone).orEmpty())
                        mutableState.update {
                            it.copy(isLoading = false, isAllDay = announcement.isAllDay, error = null)
                        }
                    }

                    is Outcome.Failure -> {
                        debug("announcement $id load failed: ${outcome.error}")
                        mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                    }
                }
            }
        }

        /** The draft the fields make or, checking them in order, the first thing wrong with them. */
        private fun draftOrProblem(): EditorCheck {
            val body = text.text.toString()
            val startsAt = parseTimeLabel(starts.text.toString(), zone)
            val endsAt = parseTimeLabel(ends.text.toString(), zone)
            return when {
                body.isBlank() -> {
                    EditorCheck.Wrong(AnnouncementProblem.EmptyText)
                }

                isUnreadable(starts.text, startsAt) || isUnreadable(ends.text, endsAt) -> {
                    EditorCheck.Wrong(AnnouncementProblem.UnreadableTime)
                }

                startsAt != null && endsAt != null && endsAt <= startsAt -> {
                    EditorCheck.Wrong(AnnouncementProblem.EndsBeforeStart)
                }

                else -> {
                    EditorCheck.Ready(
                        AdminAnnouncementDraft(
                            text = body,
                            startsAt = startsAt,
                            endsAt = endsAt,
                            isAllDay = mutableState.value.isAllDay,
                        ),
                    )
                }
            }
        }

        /** Whether something was [typed] that could not be [read] as a time. */
        private fun isUnreadable(
            typed: CharSequence,
            read: Instant?,
        ): Boolean = read == null && typed.isNotBlank()

        /** Posts [draft] as a new announcement, or replaces the one being edited with it. */
        private fun send(draft: AdminAnnouncementDraft) {
            debug("announcement save requested")
            mutableState.update { it.copy(isBusy = true, problem = null) }
            viewModelScope.launch {
                val outcome =
                    call {
                        if (announcementId == null) create(draft) else update(id = announcementId, draft = draft)
                    }
                when (outcome) {
                    is Outcome.Success -> {
                        debug("announcement saved")
                        mutableState.update { it.copy(isBusy = false, isSaved = true) }
                    }

                    is Outcome.Failure -> {
                        debug("announcement save failed: ${outcome.error}")
                        mutableState.update { it.copy(isBusy = false, error = outcome.error) }
                    }
                }
            }
        }

        /** What [request] answers on the server's announcements; without a session the account counts as signed out. */
        private suspend fun call(
            request: suspend AdminAnnouncementsApi.() -> Outcome<AdminAnnouncement>,
        ): Outcome<AdminAnnouncement> =
            sessionLookup.await()?.run { admin.announcements.request() } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
