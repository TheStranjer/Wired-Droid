package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import zone.thewired.droid.core.data.AccountRepository
import zone.thewired.droid.core.data.SessionProvider
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ComposeViewModel"

/**
 * Holds the draft of one post of one account: its text, content warning and visibility, the post it
 * replies to, its media and poll, and whether it is being sent. It is built with the account's
 * `storageKey` and the id of the post to reply to, or null for a new post. Editing the media and the
 * poll is `ComposeViewModel.addMedia` and its siblings, in `ComposeMediaEditing.kt` and
 * `ComposePollEditing.kt`, which keeps this class small; files are read through [reader].
 */
@HiltViewModel(assistedFactory = ComposeViewModel.Factory::class)
public class ComposeViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted("replyToId") private val replyToId: String?,
        sessions: SessionProvider,
        accounts: AccountRepository,
        reader: MediaReader,
        private val log: LogSink,
    ) : ViewModel() {
        /** Builds a view model for an account and an optional post to reply to; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model that writes as the account whose key is [account], replying to [replyToId] if set. */
            public fun create(
                @Assisted("account") account: String,
                @Assisted("replyToId") replyToId: String?,
            ): ComposeViewModel
        }

        /** The draft; it starts out loading the reply target when there is one. */
        internal val mutableState = MutableStateFlow(ComposeUiState(isLoadingReply = replyToId != null))

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ComposeEvent>(Channel.BUFFERED)

        /** The key of the account that writes, or null when [account] is malformed. */
        private val key: AccountKey? = AccountKey.parse(account)

        /** The session of the account, or null when it is gone. */
        private val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { key?.let { sessions.session(it) } }

        /** The stored account, which knows the server's limits and capabilities, or null when it is gone. */
        private val accountLookup: Deferred<StoredAccount?> =
            viewModelScope.async { key?.let { wanted -> accounts.accounts.first().firstOrNull { it.key == wanted } } }

        /** Reads and uploads the attached files. */
        internal val uploads: MediaUploads =
            MediaUploads(
                scope = viewModelScope,
                state = mutableState,
                reader = reader,
                session = { sessionLookup.await() },
                log = log,
            )

        /** The post's text as it is typed; the screen's field edits it directly, so no keystroke is lost. */
        public val textField: TextFieldState = TextFieldState()

        /** The content warning as it is typed. */
        public val spoilerField: TextFieldState = TextFieldState()

        /** The draft as the screen shows it; its text and warning mirror [textField] and [spoilerField]. */
        public val state: StateFlow<ComposeUiState> = mutableState.asStateFlow()

        /** What the screen should do once, such as closing after a send; each event arrives once. */
        public val events: Flow<ComposeEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                snapshotFlow { textField.text.toString() }
                    .collect { typed -> mutableState.update { it.copy(text = typed) } }
            }
            viewModelScope.launch {
                snapshotFlow { spoilerField.text.toString() }
                    .collect { typed -> mutableState.update { it.copy(spoilerText = typed) } }
            }
            viewModelScope.launch { prepare() }
        }

        /** Shows the content warning field, or hides it and leaves the warning out of the post. */
        public fun toggleSpoiler() {
            mutableState.update { it.copy(isSpoilerShown = !it.isSpoilerShown) }
        }

        /** Picks [visibility] for the post, when the server offers it. */
        public fun selectVisibility(visibility: Visibility) {
            mutableState.update { if (visibility in it.availableVisibilities) it.copy(visibility = visibility) else it }
        }

        /** Publishes the draft; a success closes the composer, a failure keeps the draft and tells the reader. */
        public fun send() {
            val draft = mutableState.value
            if (!draft.canSend()) return
            mutableState.update { it.copy(isSending = true) }
            debug("send requested (${draft.attachments.size} files, poll ${draft.poll != null})")
            viewModelScope.launch {
                val outcome = publish(draft)
                debug("send finished: ${outcome::class.simpleName.orEmpty()}")
                mutableState.update { it.copy(isSending = false) }
                queue(
                    when (outcome) {
                        is Outcome.Success -> ComposeEvent.Sent(outcome.value)
                        is Outcome.Failure -> ComposeEvent.ShowError(outcome.error)
                    },
                )
            }
        }

        /** Applies the server's limits and, for a reply, loads the post being answered. */
        private suspend fun prepare() {
            val stored = accountLookup.await()
            if (stored != null) {
                mutableState.update { draft ->
                    draft.copy(
                        maxCharacters = stored.limits.maxCharacters,
                        limits = stored.limits,
                        availableVisibilities = stored.capabilities.postVisibilities(),
                    )
                }
            }
            if (replyToId != null) loadReply(replyToId, stored?.handle)
        }

        /** Loads the post [postId] and starts the draft as a reply to it, leaving [own] out of the mentions. */
        private suspend fun loadReply(
            postId: String,
            own: Handle?,
        ) {
            val outcome =
                sessionLookup.await()?.run { timelines.thread(postId) } ?: Outcome.Failure(SessionError.Unauthorized)
            when (outcome) {
                is Outcome.Success -> {
                    mutableState.update { it.replyingTo(outcome.value.focus, own) }
                    prefillFields(mutableState.value)
                }

                is Outcome.Failure -> {
                    mutableState.update { it.copy(isLoadingReply = false) }
                    queue(ComposeEvent.ShowError(outcome.error))
                }
            }
        }

        /** Writes the text and warning of [prefilled] into the fields that are still empty. */
        private fun prefillFields(prefilled: ComposeUiState) {
            if (textField.text.isEmpty()) textField.setTextAndPlaceCursorAtEnd(prefilled.text)
            if (spoilerField.text.isEmpty()) spoilerField.setTextAndPlaceCursorAtEnd(prefilled.spoilerText)
        }

        /** Publishes [draft]; without a session the account counts as signed out. */
        private suspend fun publish(draft: ComposeUiState): Outcome<Post> =
            sessionLookup.await()?.run { publishing.publish(draft.toPostDraft(replyToId)) }
                ?: Outcome.Failure(SessionError.Unauthorized)

        /** Queues [event] for the screen. */
        private fun queue(event: ComposeEvent) {
            eventChannel.trySend(event)
        }

        /** Writes [message] to the log at the debug level. */
        private fun debug(message: String) {
            log.log(LogLevel.Debug, LOG_TAG, message)
        }
    }
