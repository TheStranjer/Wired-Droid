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
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.paging.sessionPager
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Chat
import zone.thewired.droid.core.model.ConversationSummary
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.Page
import zone.thewired.droid.core.protocol.session.SessionError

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
    ) : ViewModel() {
        /** Builds a view model for an account; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model of the messages of the account whose key is [account]. */
            public fun create(account: String): MessagesViewModel
        }

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { AccountKey.parse(account)?.let { sessions.session(it) } }

        /** The section the reader picked, or null while the default applies. */
        private val pickedSection = MutableStateFlow<MessagesSection?>(null)

        /** Whether the account's server has chats; false until the session is known. */
        public val hasChats: StateFlow<Boolean> =
            flow { emit(sessionLookup.await()?.run { capabilities.has(Capability.ChatMessages) } == true) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = false)

        /** The section shown: the picked one, else chats where there are some, else conversations. */
        public val section: StateFlow<MessagesSection> =
            combine(hasChats, pickedSection) { isChatAvailable, picked ->
                if (isChatAvailable) picked ?: MessagesSection.Chats else MessagesSection.Conversations
            }.stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = MessagesSection.Conversations)

        /** The conversations, newest first. */
        public val conversations: Flow<PagingData<ConversationSummary>> =
            sessionPager { cursor -> load { session -> session.directMessages.conversations(cursor) } }
                .flow
                .cachedIn(viewModelScope)

        /** The chats, newest first; they fail as unsupported on a server without chats. */
        public val chats: Flow<PagingData<Chat>> =
            sessionPager { cursor -> load { session -> session.directMessages.chats(cursor) } }
                .flow
                .cachedIn(viewModelScope)

        /** Shows [section]; chats are ignored where the server has none. */
        public fun selectSection(section: MessagesSection) {
            pickedSection.value = section
        }

        /** One page from the session, or an unauthorized failure when the account has no session. */
        private suspend fun <T> load(fetch: suspend (AccountSession) -> Outcome<Page<T>>): Outcome<Page<T>> {
            val session = sessionLookup.await() ?: return Outcome.Failure(SessionError.Unauthorized)
            return fetch(session)
        }
    }
