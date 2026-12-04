package zone.thewired.droid.feature.dms

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.data.sessionFor
import zone.thewired.droid.core.data.streaming.StreamHub
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Author
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ChatMessage
import zone.thewired.droid.core.model.MediaAttachment
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Cursor
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.ProfileLinkTarget
import zone.thewired.droid.core.protocol.session.SessionError
import zone.thewired.droid.core.protocol.session.StreamEvent
import zone.thewired.droid.core.protocol.session.profileLinkTarget
import zone.thewired.droid.core.ui.richtext.RichLink
import java.util.concurrent.ConcurrentHashMap

/** The identifier of the assisted account argument, which Dagger needs to tell two strings apart. */
private const val ACCOUNT = "account"

/** The identifier of the assisted chat id argument. */
private const val CHAT_ID = "chatId"

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ChatViewModel"

/** The key the draft is kept under in the saved state. */
private const val DRAFT_KEY = "draft"

/**
 * Holds one chat of one account: its messages, the draft of the next one and the sending of it. It
 * is built with the account's `storageKey` and the chat's id. The draft outlives the process through
 * the saved state. The messages are loaded once and refreshed in place when the chat changes.
 */
@HiltViewModel(assistedFactory = ChatViewModel.Factory::class)
public class ChatViewModel
    @AssistedInject
    constructor(
        @Assisted(ACCOUNT) account: String,
        @Assisted(CHAT_ID) private val chatId: String,
        sessions: SessionProvider,
        hub: StreamHub,
        savedState: SavedStateHandle,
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
        private val sessionLookup: Deferred<AccountSession?> = viewModelScope.async { sessions.sessionFor(account) }

        /** Where requests to load the messages again wait until the screen collects them. */
        private val refreshChannel = Channel<Unit>(Channel.CONFLATED)

        /** The ids of the messages this view model sent, so their echo on the stream is not loaded twice. */
        private val sentIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

        /** The other account of the chat, once known. */
        private val participantState = MutableStateFlow<Author?>(null)

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ChatEvent>(Channel.BUFFERED)

        /** What the screen shows besides the messages; every change goes through [update]. */
        private val stateFlow = MutableStateFlow(ChatUiState(ownId = AccountKey.parse(account)?.userId.orEmpty()))

        /** What the screen shows besides the messages. */
        public val state: StateFlow<ChatUiState> = stateFlow.asStateFlow()

        /**
         * The next message as it is typed; the screen's field edits it directly, so no keystroke is lost. It
         * is kept in the saved state, so it survives the process.
         */
        public val draft: TextFieldState = TextFieldState(initialText = savedState[DRAFT_KEY] ?: "")

        /** What the screen should do once, such as showing a failure; each event arrives once. */
        public val events: Flow<ChatEvent> = eventChannel.receiveAsFlow()

        /** Each item asks the screen to load the messages again in place, keeping what is shown meanwhile. */
        public val refreshRequests: Flow<Unit> = refreshChannel.receiveAsFlow()

        /** The messages of the chat, newest first; [refreshRequests] asks the screen to load them again. */
        public val messages: Flow<PagingData<ChatMessage>> =
            sessionPager { cursor -> loadMessages(cursor) }.flow.cachedIn(viewModelScope)

        init {
            if (draft.text.isNotEmpty()) debug("draft restored from saved state (${draft.text.length} chars)")
            viewModelScope.launch {
                snapshotFlow { draft.text.toString() }.collect { savedState[DRAFT_KEY] = it }
            }
            viewModelScope.launch {
                val participant = findParticipant()
                val handle = participant?.run { handle.toString() }
                participantState.value = participant
                stateFlow.update { it.copy(handle = handle) }
                debug("participant: ${handle ?: "none"}")
            }
            AccountKey.parse(account)?.let { key ->
                viewModelScope.launch {
                    hub
                        .events(key)
                        .filterIsInstance<StreamEvent.ChatUpdated>()
                        .collect { event -> if (event.chat.id == chatId) onChatUpdated(event.chat) }
                }
            }
        }

        /**
         * Sends the draft, without the whitespace around it, unless there is nothing else or a message
         * is on its way. A sent draft is cleared and the messages are loaded again; a failed one stays.
         */
        public fun send() {
            val text = draft.text.toString().trim()
            if (text.isEmpty() || stateFlow.value.isSending) return
            stateFlow.update { it.copy(isSending = true) }
            debug("send requested (${text.length} chars)")
            viewModelScope.launch {
                val session = sessionLookup.await()
                val outcome = session?.run { directMessages.sendChatMessage(chatId = chatId, text = text) }
                when (outcome) {
                    is Outcome.Success -> {
                        debug("message sent")
                        if (draft.text.toString().trim() == text) draft.clearText()
                        sentIds += outcome.value.id
                        requestRefresh("message sent")
                    }

                    is Outcome.Failure -> {
                        debug("send failed: ${outcome.error}")
                        eventChannel.trySend(ChatEvent.ShowError(outcome.error))
                    }

                    null -> {
                        eventChannel.trySend(ChatEvent.ShowError(SessionError.Unauthorized))
                    }
                }
                stateFlow.update { it.copy(isSending = false) }
            }
        }

        /** Loads the messages again for [chat]'s update, unless its newest message is one this view model sent. */
        private fun onChatUpdated(chat: Chat) {
            val newest = chat.lastMessage?.id
            if (newest != null && newest in sentIds) {
                debug("chat update is our own message, skipped")
            } else {
                requestRefresh("chat updated")
            }
        }

        /** Asks the screen to load the messages again, noting [reason]. */
        private fun requestRefresh(reason: String) {
            debug("refresh requested ($reason)")
            refreshChannel.trySend(Unit)
        }

        /**
         * Answers a tap on [link]: a web link opens outside the app, a hashtag opens its timeline, and a mention
         * opens the profile the server resolves it to, or its web page when the server knows no such account.
         */
        public fun onLinkClick(link: RichLink) {
            when (link) {
                is RichLink.Url -> eventChannel.trySend(ChatEvent.OpenUrl(url = link.url))
                is RichLink.Hashtag -> eventChannel.trySend(ChatEvent.OpenHashtag(name = link.name))
                is RichLink.Mention -> viewModelScope.launch { eventChannel.trySend(resolve(link.url)) }
            }
        }

        /** Opens the profile of the other account of the chat, once it is known. */
        public fun onOpenParticipant() {
            participantState.value?.let { eventChannel.trySend(ChatEvent.OpenProfile(accountId = it.id)) }
        }

        /** The event a tap on a mention of the profile at [url] leads to. */
        private suspend fun resolve(url: String): ChatEvent {
            debug("mention tapped, resolving")
            val target = sessionLookup.await()?.search.profileLinkTarget(url)
            debug("mention resolved: $target")
            return when (target) {
                is ProfileLinkTarget.Account -> ChatEvent.OpenProfile(accountId = target.accountId)
                is ProfileLinkTarget.Web -> ChatEvent.OpenUrl(url = target.url)
                is ProfileLinkTarget.Failed -> ChatEvent.ShowError(error = target.error)
            }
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
