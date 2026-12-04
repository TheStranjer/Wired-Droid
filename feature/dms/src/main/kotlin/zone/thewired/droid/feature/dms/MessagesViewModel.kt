package zone.thewired.droid.feature.dms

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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import kotlin.time.Duration.Companion.seconds

/** How long the live updates of a list must stay quiet before the list is loaded again. */
private val RELOAD_QUIET_PERIOD = 1.seconds

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "MessagesViewModel"

/**
 * Holds the private messages of one account: which section is shown, and the pages of its
 * conversations and chats. It is built with the account's `storageKey`.
 */
@HiltViewModel(assistedFactory = MessagesViewModel.Factory::class)
public class MessagesViewModel
    @AssistedInject
    constructor(
        @Assisted account: String,
        sessions: SessionProvider,
        hub: StreamHub,
        /** Where the steps of the loads are noted. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the messages of the account whose key is [account]. */
            public fun create(account: String): MessagesViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** The section the reader picked, or null while the default applies. */
        private val pickedSection = MutableStateFlow<MessagesSection?>(null)

        /** Whether the account's server has chats; false until the session is known. */
        private val hasChats: Flow<Boolean> =
            flow { emit(sessionLookup.await()?.run { capabilities.has(Capability.ChatMessages) } == true) }

        /**
         * What the screen shows besides the lists: whether there are chats, and the section shown (the picked one,
         * else chats where there are some, else conversations).
         */
        public val state: StateFlow<MessagesUiState> =
            combine(hasChats, pickedSection) { isChatAvailable, picked ->
                MessagesUiState(
                    hasChats = isChatAvailable,
                    section = if (isChatAvailable) picked ?: MessagesSection.Chats else MessagesSection.Conversations,
                )
            }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = MessagesUiState())

        /** Counts the times the conversations must be loaded again; each change starts a new load. */
        private val conversationReloads = MutableStateFlow(0)

        /** Counts the times the chats must be loaded again; each change starts a new load. */
        private val chatReloads = MutableStateFlow(0)

        /** The conversations, newest first, loaded again when the server says one changed. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val conversations: Flow<PagingData<ConversationSummary>> =
            conversationReloads
                .flatMapLatest { pagesOf { session, cursor -> session.directMessages.conversations(cursor) } }
                .cachedIn(viewModelScope)

        /** The chats, newest first, loaded again when the server says one changed; unsupported without chats. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val chats: Flow<PagingData<Chat>> =
            chatReloads
                .flatMapLatest { pagesOf { session, cursor -> session.directMessages.chats(cursor) } }
                .cachedIn(viewModelScope)

        init {
            AccountKey.parse(account)?.let { key ->
                reloadOnEach<StreamEvent.ConversationUpdated>(hub.events(key), conversationReloads)
                reloadOnEach<StreamEvent.ChatUpdated>(hub.events(key), chatReloads)
            }
        }

        /** Shows [section]; chats are ignored where the server has none. */
        public fun selectSection(section: MessagesSection) {
            debug("section switched to $section")
            pickedSection.value = section
        }

        /** Counts up [reloads] once for each burst of [T] events in [events]: a second of quiet ends a burst. */
        @OptIn(FlowPreview::class)
        private inline fun <reified T : StreamEvent> reloadOnEach(
            events: Flow<StreamEvent>,
            reloads: MutableStateFlow<Int>,
        ) {
            viewModelScope.launch {
                events.filterIsInstance<T>().debounce(RELOAD_QUIET_PERIOD).collect {
                    reloads.update { count ->
                        count + 1
                    }
                }
            }
        }

        /** The pages that [fetch] loads from the session of the account. */
        private fun <T : Any> pagesOf(
            fetch: suspend (AccountSession, Cursor?) -> Outcome<Page<T>>,
        ): Flow<PagingData<T>> = sessionPager { cursor -> load { session -> fetch(session, cursor) } }.flow

        /** One page from the session, or an unauthorized failure when the account has no session. */
        private suspend fun <T> load(fetch: suspend (AccountSession) -> Outcome<Page<T>>): Outcome<Page<T>> {
            debug("page requested (${state.value.section})")
            val session =
                sessionLookup.await() ?: run {
                    debug("no session for the account")
                    return Outcome.Failure(SessionError.Unauthorized)
                }
            return fetch(session).also(::notePage)
        }

        /** Notes in the log what a page request gave. */
        private fun notePage(outcome: Outcome<Page<*>>) {
            val next = if (outcome is Outcome.Success && outcome.value.next != null) "present" else "absent"
            when (outcome) {
                is Outcome.Success -> debug("page arrived: ${outcome.value.items.size} items, next cursor $next")
                is Outcome.Failure -> debug("page failed: ${outcome.error}")
            }
        }

        /** Writes one step to the log. */
        private fun debug(message: String) {
            log.log(level = LogLevel.Debug, tag = LOG_TAG, message = message)
        }
    }
