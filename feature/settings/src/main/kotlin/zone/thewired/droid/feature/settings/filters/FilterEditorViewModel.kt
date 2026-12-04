package zone.thewired.droid.feature.settings.filters

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.FilterAction
import zone.thewired.droid.core.model.FilterContext
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.FilterDraft
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import kotlin.time.Clock

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "FilterEditorViewModel"

/**
 * Holds the creation or the edit of one content filter of an account: its title and keywords as the reader types
 * them in [TextFieldState]s, and its contexts, action and expiry. It is built with the account's `storageKey` and
 * the filter's id, or null for a new filter.
 */
@HiltViewModel(assistedFactory = FilterEditorViewModel.Factory::class)
public class FilterEditorViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        /** The id of the filter being edited, or null for a new one. */
        @Assisted("filterId") private val filterId: String?,
        sessions: SessionProvider,
        /** Tells the time, to keep an existing expiry. */
        private val clock: Clock,
        /** Where the view model writes what it is doing, for failure reports. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for one filter of an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The editor of the filter [filterId] (null: a new filter) of the account whose key is [account]. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("filterId") filterId: String?,
            ): FilterEditorViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The editor as the screen shows it, apart from the text. */
        private val mutableState = MutableStateFlow(FilterEditorUiState(isLoading = filterId != null))

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<FilterEditorEvent>(Channel.BUFFERED)

        /** The ids of the saved keywords the reader removed. */
        private val removedIds: MutableList<String> = mutableListOf()

        /** The title as it is typed. */
        public val title: TextFieldState = TextFieldState()

        /** The keywords as they are typed; a new filter starts with one empty row. */
        public val keywords: SnapshotStateList<KeywordRow> = mutableStateListOf()

        /** The editor as the screen shows it, apart from the text. */
        public val state: StateFlow<FilterEditorUiState> = mutableState.asStateFlow()

        /** What the screen should do once; each event arrives once. */
        public val events: Flow<FilterEditorEvent> = eventChannel.receiveAsFlow()

        init {
            if (filterId == null) keywords.add(KeywordRow())
            viewModelScope.launch { load() }
        }

        /** Adds an empty keyword row; where filters hold one keyword, it changes nothing once there is one. */
        public fun addKeyword() {
            if (!mutableState.value.hasFilterGroups && keywords.isNotEmpty()) return
            keywords.add(KeywordRow())
        }

        /**
         * Removes the keyword row at [index], remembering a saved keyword's id to remove it on save; a missing
         * row changes nothing.
         */
        public fun removeKeyword(index: Int) {
            if (index !in keywords.indices) return
            val row = keywords.removeAt(index)
            row.id?.let { removedIds.add(it) }
        }

        /** Makes the keyword at [index] match whole words only, or not. */
        public fun setWholeWord(
            index: Int,
            isWholeWord: Boolean,
        ) {
            val row = keywords.getOrNull(index) ?: return
            keywords[index] = row.copy(isWholeWord = isWholeWord)
        }

        /** Turns the filter on or off in [context]. */
        public fun setContext(
            context: FilterContext,
            isOn: Boolean,
        ) {
            mutableState.update { it.copy(contexts = if (isOn) it.contexts + context else it.contexts - context) }
        }

        /** Sets what the filter does; where filters cannot warn, it stays [FilterAction.Hide]. */
        public fun setAction(action: FilterAction) {
            mutableState.update { it.copy(action = action).restricted() }
        }

        /** Sets how long the filter applies once saved. */
        public fun setExpiry(expiry: FilterExpiry) {
            mutableState.update { it.copy(expiry = expiry) }
        }

        /** Saves the filter: a success asks the screen to close; a problem or a failure keeps the edit and says why. */
        public fun save() {
            if (mutableState.value.isSaving) return
            val draft = buildDraft()
            debug(
                "save requested: ${draft.keywords.size} keywords, ${draft.removedKeywordIds.size} removed, " +
                    "expiry ${mutableState.value.expiry.name}",
            )
            val problem = problemWith(draft)
            if (problem != null) {
                debug("save refused: $problem")
                mutableState.update { it.copy(problem = problem) }
                return
            }
            mutableState.update { it.copy(isSaving = true, problem = null, error = null) }
            viewModelScope.launch {
                val api = sessionLookup.await()?.filters
                when (val outcome = api.save(filterId = filterId, draft = draft)) {
                    is Outcome.Success -> {
                        debug("saved")
                        eventChannel.trySend(FilterEditorEvent.Saved)
                    }

                    is Outcome.Failure -> {
                        debug("save failed: ${outcome.error}")
                        mutableState.update { it.copy(isSaving = false, error = outcome.error) }
                    }
                }
            }
        }

        /** Learns what the server's filters can do and, for an existing filter, loads it into the fields. */
        private suspend fun load() {
            val session = sessionLookup.await()
            val hasFilterGroups = session?.run { capabilities.has(Capability.FilterGroups) } != false
            mutableState.update { it.copy(hasFilterGroups = hasFilterGroups).restricted() }
            val id = filterId ?: return
            debug("load requested: $id")
            val listed = session?.run { filters.filters() } ?: Outcome.Failure(SessionError.Unauthorized)
            when (val outcome = listed.pick(id)) {
                is Outcome.Success -> {
                    val filter = outcome.value
                    debug("filter arrived: ${filter.keywords.size} keywords")
                    title.setTextAndPlaceCursorAtEnd(filter.title)
                    keywords.clear()
                    keywords.addAll(
                        filter.keywords.map { saved ->
                            KeywordRow(
                                id = saved.id,
                                text = TextFieldState(saved.keyword),
                                isWholeWord = saved.isWholeWord,
                            )
                        },
                    )
                    mutableState.update { it.showing(filter = filter, now = clock.now()) }
                }

                is Outcome.Failure -> {
                    debug("load failed: ${outcome.error}")
                    mutableState.update { it.copy(isLoading = false, error = outcome.error) }
                }
            }
        }

        /** The filter as the reader wrote it; blank keyword rows are left out. */
        private fun buildDraft(): FilterDraft {
            val current = mutableState.value
            val written =
                keywords
                    .asSequence()
                    .map { it.toKeyword() }
                    .filter { it.keyword.isNotEmpty() }
                    .toList()
            val typedTitle = title.text.trim().toString()
            return FilterDraft(
                title = if (current.hasFilterGroups) typedTitle else written.firstOrNull()?.keyword.orEmpty(),
                contexts = current.contexts,
                action = current.action,
                keywords = written,
                removedKeywordIds = removedIds.toList(),
                expiresInSeconds = current.secondsToExpiry(clock.now()),
            )
        }

        /** What keeps [draft] from being saved, or null. */
        private fun problemWith(draft: FilterDraft): FilterProblem? =
            when {
                mutableState.value.hasFilterGroups && draft.title.isEmpty() -> FilterProblem.NoTitle
                draft.keywords.isEmpty() -> FilterProblem.NoKeyword
                draft.contexts.isEmpty() -> FilterProblem.NoContext
                else -> null
            }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
