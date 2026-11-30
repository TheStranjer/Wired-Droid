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
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.ui.richtext.RichLink

/** The identifier of the assisted account argument, which Dagger needs to tell two strings apart. */
private const val ACCOUNT = "account"

/** The identifier of the assisted chat id argument. */
private const val CHAT_ID = "chatId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ChatViewModel"

/**
 * Holds one chat of one account: its messages, the draft of the next one and the sending of it. It
 * is built with the account's `storageKey` and the chat's id.
 */
@HiltViewModel(assistedFactory = ChatViewModel.Factory::class)
public class ChatViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        @Assisted(CHAT_ID) private val chatId: String,
        sessions: SessionProvider,
        hub: StreamHub,
        /** Where the steps of the loads and sends are noted. */
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account and a chat; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the chat [chatId] of the account whose key is [account]. */
            public fun create(
                @Assisted(ACCOUNT) account: String,
                @Assisted(CHAT_ID) chatId: String,
            ): ChatViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** Counts the times the messages must be loaded again; each change starts a new load. */
        private val refreshTrigger = MutableStateFlow(0)

        /** The text typed but not sent yet. */
        private val draftState = MutableStateFlow("")

        /** Whether a message is on its way. */
        private val sendingState = MutableStateFlow(false)

        /** The other account of the chat, once known. */
        private val participantState = MutableStateFlow<Author?>(null)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ChatEvent>(Channel.BUFFERED)

        /** The server's id of the account this view model acts as, to tell its messages from the others'. */
        public val ownId: String? = AccountKey.parse(account)?.userId

        /** The text typed but not sent yet. */
        public val draft: StateFlow<String> = draftState.asStateFlow()

        /** Whether a message is on its way; sending is off meanwhile. */
        public val sending: StateFlow<Boolean> = sendingState.asStateFlow()

        /** The other account of the chat, or null when it is not known (yet). */
        public val participant: StateFlow<Author?> = participantState.asStateFlow()

        /** What the screen should do once, such as showing a failure; each event arrives once. */
        public val events: Flow<ChatEvent> = eventChannel.receiveAsFlow()

        /** The messages of the chat, newest first, loaded again after each message that was sent. */
        @OptIn(ExperimentalCoroutinesApi::class)
        public val messages: Flow<PagingData<ChatMessage>> =
            refreshTrigger
                .flatMapLatest { sessionPager { cursor -> loadMessages(cursor) }.flow }
                .cachedIn(viewModelScope)

        init {
            viewModelScope.launch { participantState.value = findParticipant() }
            AccountKey.parse(account)?.let { key ->
                viewModelScope.launch {
                    hub
                        .events(key)
                        .filterIsInstance<StreamEvent.ChatUpdated>()
                        .collect { event -> if (event.chat.id == chatId) refreshTrigger.update { it + 1 } }
                }
            }
        }

        /** Replaces the draft with [text]. */
        public fun onDraftChange(text: String) {
            draftState.value = text
        }

        /**
         * Sends the draft, without the whitespace around it, unless there is nothing else or a message
         * is on its way. A sent draft is cleared and the messages are loaded again; a failed one stays.
         */
        public fun send() {
            val text = draftState.value.trim()
            if (text.isEmpty() || sendingState.value) return
            sendingState.value = true
            debug("send requested (${text.length} chars)")
            viewModelScope.launch {
                val session = sessionLookup.await()
                val outcome = session?.run { directMessages.sendChatMessage(chatId = chatId, text = text) }
                when (outcome) {
                    is Outcome.Success -> {
                        debug("message sent")
                        draftState.update { current -> if (current.trim() == text) "" else current }
                        refreshTrigger.update { it + 1 }
                    }

                    is Outcome.Failure -> {
                        debug("send failed: ${outcome.error}")
                        eventChannel.trySend(ChatEvent.ShowError(outcome.error))
                    }

                    null -> {
                        eventChannel.trySend(ChatEvent.ShowError(SessionError.Unauthorized))
                    }
                }
                sendingState.value = false
            }
        }

        /** Opens the address behind [link] outside the app. */
        public fun onLinkClick(link: RichLink) {
            val url =
                when (link) {
                    is RichLink.Url -> link.url
                    is RichLink.Mention -> link.url
                    is RichLink.Hashtag -> link.url
                }
            eventChannel.trySend(ChatEvent.OpenUrl(url))
        }

        /** Opens the file [attachment] outside the app. */
        public fun onOpenAttachment(attachment: MediaAttachment) {
            eventChannel.trySend(ChatEvent.OpenUrl(attachment.url))
        }

        /** One page of the chat's messages; without a session the account counts as signed out. */
        private suspend fun loadMessages(cursor: Cursor?): Outcome<Page<ChatMessage>> {
            debug("page requested (${if (cursor == null) "first" else "next"})")
            val session =
                sessionLookup.await() ?: run {
                    debug("no session for the account")
                    return Outcome.Failure(SessionError.Unauthorized)
                }
            return session.directMessages.chatMessages(chatId = chatId, cursor = cursor).also(::notePage)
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

        /** The other account of the chat, from the newest page of chats; null when it is not on it. */
        private suspend fun findParticipant(): Author? {
            val session = sessionLookup.await() ?: return null
            val outcome = session.directMessages.chats(cursor = null)
            return (outcome as? Outcome.Success)
                ?.value
                ?.items
                ?.firstOrNull { it.id == chatId }
                ?.participant
        }
    }
