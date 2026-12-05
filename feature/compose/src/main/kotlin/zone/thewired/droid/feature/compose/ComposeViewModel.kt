package zone.thewired.droid.feature.compose

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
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
import zone.thewired.droid.core.data.StoredAccount
import zone.thewired.droid.core.data.interactions.PostStore
import zone.thewired.droid.core.logging.LogLevel
import zone.thewired.droid.core.logging.LogSink
import zone.thewired.droid.core.model.AccountKey
import zone.thewired.droid.core.model.Handle
import zone.thewired.droid.core.model.Post
import zone.thewired.droid.core.model.Visibility
import zone.thewired.droid.core.protocol.Capability
import zone.thewired.droid.core.protocol.has
import zone.thewired.droid.core.protocol.session.AccountSession
import zone.thewired.droid.core.protocol.session.Outcome
import zone.thewired.droid.core.protocol.session.SessionError
import java.util.UUID

/** The name this view model writes its log lines under. */
private const val LOG_TAG = "ComposeViewModel"

/** The name the text is saved under, to survive the process. */
private const val TEXT_KEY = "text"

/** The name the content warning is saved under, to survive the process. */
private const val SPOILER_KEY = "spoiler"

/**
 * Holds the draft of one post of one account: its text, content warning and visibility, the post it
 * replies to or quotes, its media and poll, and whether it is being sent. It is built with the account's
 * `storageKey` and the [ComposeStart] it begins from. Editing the media and the
 * poll is `ComposeViewModel.addMedia` and its siblings, in `ComposeMediaEditing.kt` and
 * `ComposePollEditing.kt`, which keeps this class small, as does `ComposeReplyRecovery.kt` for going on
 * without a reply target, `ComposeDraftSaving.kt` for keeping the draft on the device,
 * `ComposeDefaultVisibility.kt` for starting at the account's default visibility and `ComposeEditing.kt` for
 * editing a published post, whose draft is never kept on the device.
 */
@HiltViewModel(assistedFactory = ComposeViewModel.Factory::class)
public class ComposeViewModel
    @AssistedInject
    constructor(
        @Assisted("account") account: String,
        @Assisted private val start: ComposeStart,
        dependencies: ComposeDependencies,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        /** Where breadcrumbs go. */
        private val log: LogSink = dependencies.log

        /** Where an edited post goes so every list shows it. */
        internal val posts: PostStore = dependencies.posts

        /** Builds a view model for an account and what its composer starts from; Hilt implements it. */
        @AssistedFactory
        public interface Factory {
            /** The view model that writes as the account [account], beginning as [start] says. */
            public fun create(
                @Assisted("account") account: String,
                start: ComposeStart,
            ): ComposeViewModel
        }

        /**
         * The draft; it starts out loading the reply target and the quoted post when there are any. A direct
         * message is direct before anything has loaded, so an early send cannot make it public.
         */
        internal val mutableState =
            MutableStateFlow(
                ComposeUiState(
                    visibility = if (start.isDirect) Visibility.Direct else Visibility.Public,
                    isLoadingReply = start.replyToId != null,
                    isReply = start.replyToId != null,
                    isLoadingQuote = start.quoteId != null,
                    isLoadingEdit = start.editId != null,
                ),
            )

        /** Where events wait until the screen collects them. */
        private val eventChannel = Channel<ComposeEvent>(Channel.BUFFERED)

        /**
         * The key that makes the server create this draft's post once, however often a send is retried. It is
         * replaced only after a failure the server answered, which means it created nothing.
         */
        internal var idempotencyKey: String = UUID.randomUUID().toString()

        /** Keeps the draft of this context on the device. */
        internal val keeper =
            DraftKeeper(
                store = dependencies.drafts,
                account = account,
                context = draftContext(replyToId = start.replyToId, quoteId = start.quoteId),
                clock = dependencies.clock,
                log = log,
            )

        /** The text the composer wrote itself, which alone is not worth keeping. */
        internal var prefilled = ""

        /** Whether the kept draft was looked up; nothing is saved before, so an early close cannot wipe it. */
        internal var isRestored = false

        /** Whether a kept draft was put back. */
        internal var isDraftRestored = false

        /** Whether the reader picked a visibility, which a default never overrides. */
        internal var isVisibilityChosen = false
            private set

        /** The recipients of the kept draft, applied once the reply target is known; null without a kept draft. */
        internal var keptAddressed: List<String>? = null

        /** Whether the text survived the process, so it is newer than the kept draft's. */
        internal val hasSavedText: Boolean = savedState.get<String>(TEXT_KEY) != null

        /** Whether the content warning survived the process. */
        internal val hasSavedSpoiler: Boolean = savedState.get<String>(SPOILER_KEY) != null

        /** The key of the account that writes, or null when [account] is malformed. */
        internal val key: AccountKey? = AccountKey.parse(account)

        /** The session of the account, or null when it is gone. */
        internal val sessionLookup: Deferred<AccountSession?> =
            viewModelScope.async { key?.let { dependencies.sessions.session(it) } }

        /** The stored account, which knows the server's limits and capabilities, or null when it is gone. */
        private val accountLookup: Deferred<StoredAccount?> =
            viewModelScope.async {
                key?.let { wanted ->
                    dependencies.accounts.accounts
                        .first()
                        .firstOrNull { it.key == wanted }
                }
            }

        /** Reads and uploads the attached files. */
        internal val uploads: MediaUploads =
            MediaUploads(
                scope = viewModelScope,
                state = mutableState,
                reader = dependencies.reader,
                session = { sessionLookup.await() },
                log = log,
            )

        /** The post's text as it is typed; the screen's field edits it directly, so no keystroke is lost. */
        public val textField: TextFieldState = TextFieldState(initialText = savedState.get<String>(TEXT_KEY).orEmpty())

        /** The content warning as it is typed. */
        public val spoilerField: TextFieldState =
            TextFieldState(initialText = savedState.get<String>(SPOILER_KEY).orEmpty())

        /** The draft as the screen shows it; its text and warning mirror [textField] and [spoilerField]. */
        public val state: StateFlow<ComposeUiState> = mutableState.asStateFlow()

        /** What the screen should do once, such as closing after a send; each event arrives once. */
        public val events: Flow<ComposeEvent> = eventChannel.receiveAsFlow()

        init {
            viewModelScope.launch {
                snapshotFlow { textField.text.toString() }
                    .collect { typed ->
                        savedState[TEXT_KEY] = typed
                        mutableState.update { it.copy(text = typed) }
                    }
            }
            viewModelScope.launch {
                snapshotFlow { spoilerField.text.toString() }
                    .collect { typed ->
                        savedState[SPOILER_KEY] = typed
                        mutableState.update { it.copy(spoilerText = typed) }
                    }
            }
            viewModelScope.launch { prepare() }
        }

        /** Picks [visibility] for the post, when the server offers it. */
        public fun selectVisibility(visibility: Visibility) {
            if (visibility !in mutableState.value.availableVisibilities) return
            isVisibilityChosen = true
            mutableState.update { it.copy(visibility = visibility) }
        }

        /**
         * Publishes the draft once the server has its files ready and their descriptions; a success closes the
         * composer, a failure, of the post, of a file waited for or of a description, keeps the draft and offers
         * a retry. An edit is saved the same way, its descriptions travelling with it.
         */
        public fun send() {
            val draft = mutableState.value
            if (!draft.canSend()) return
            mutableState.update { it.copy(isSending = true, sendFailure = null) }
            debug("send requested (${draft.attachments.size} files, poll ${draft.poll != null})")
            if (draft.isProcessingMedia) debug("send waits for processing")
            viewModelScope.launch {
                val editing = draft.editing
                val blocker = readyToPublish(isDescribing = editing == null)
                when {
                    blocker != null -> {
                        failSend(blocker)
                    }

                    editing != null -> {
                        saveEdit(draft = mutableState.value, editing = editing)
                    }

                    else -> {
                        val outcome = publish(mutableState.value)
                        debug("send finished: ${outcome::class.simpleName.orEmpty()}")
                        when (outcome) {
                            is Outcome.Success -> {
                                mutableState.update { it.copy(isSending = false) }
                                finishDraft()
                                queue(ComposeEvent.Sent(outcome.value))
                            }

                            is Outcome.Failure -> {
                                failSend(outcome.error)
                            }
                        }
                    }
                }
            }
        }

        /** Shows [error] with a retry; after a failure the server answered, the next send gets a new key. */
        internal fun failSend(error: SessionError) {
            if (error is SessionError.Network) {
                debug("send failed without an answer: idempotency key kept")
            } else {
                idempotencyKey = UUID.randomUUID().toString()
                debug("send failed with an answer: new idempotency key")
            }
            mutableState.update { it.copy(isSending = false, sendFailure = error) }
        }

        /** Loads the post being answered again, after it failed or when the reader asks from the dialog. */
        public fun retryReply() {
            val postId = start.replyToId ?: return
            if (mutableState.value.isLoadingReply) return
            debug("reply retry requested ($postId)")
            mutableState.update { draft ->
                draft.copy(
                    isLoadingReply = true,
                    replyFailure = null,
                    isReplyUnchecked = false,
                    isReplyVisibilityAsked = false,
                )
            }
            viewModelScope.launch { loadReply(postId) }
        }

        /**
         * Applies the server's limits, then loads the post being edited. A new post instead gets the account's
         * default visibility and what [start] asks for, its kept draft, and the posts answered and quoted.
         */
        private suspend fun prepare() {
            val stored = accountLookup.await()
            if (stored != null) {
                mutableState.update { draft ->
                    draft.copy(
                        maxCharacters = stored.limits.maxCharacters,
                        accountHandle = stored.handle.toString(),
                        limits = stored.limits,
                        availableVisibilities = stored.capabilities.postVisibilities(),
                        isMarkdownAvailable = stored.capabilities.has(Capability.MarkdownPosts),
                        isPollAvailable = stored.capabilities.has(Capability.Polls),
                    )
                }
            }
            if (start.editId != null) {
                loadEdit(start.editId)
            } else {
                applyDefaultVisibility(sessionLookup.await())
                applyStart(start)
                restoreDraft()
                if (start.replyToId != null) loadReply(start.replyToId)
                if (start.quoteId != null) loadQuote(start.quoteId)
            }
        }

        /**
         * Loads the post [postId] and starts the draft as a reply to it, leaving the own account out of the
         * mentions, which go outside the text where the server can address them there. A failure is kept in
         * the state until the reader retries or continues.
         */
        private suspend fun loadReply(postId: String) {
            val stored = accountLookup.await()
            val isAddressedOutsideText = stored?.run { capabilities.has(Capability.ExplicitAddressing) } == true
            debug("reply target requested ($postId)")
            when (val outcome = fetchPost(postId)) {
                is Outcome.Success -> {
                    debug("reply target arrived, addressed outside the text: $isAddressedOutsideText")
                    mutableState.update { draft ->
                        val replying = draft.replyingTo(outcome.value, stored?.handle, isAddressedOutsideText)
                        keptAddressed?.let { replying.readdressing(it) } ?: replying
                    }
                    prefillFields(mutableState.value)
                }

                is Outcome.Failure -> {
                    debug("reply target failed: ${outcome.error::class.simpleName.orEmpty()}")
                    mutableState.update { it.copy(isLoadingReply = false, replyFailure = outcome.error) }
                }
            }
        }

        /** Loads the post [postId] and makes it the post this draft quotes; the text is left alone. */
        private suspend fun loadQuote(postId: String) {
            debug("quoted post requested ($postId)")
            when (val outcome = fetchPost(postId)) {
                is Outcome.Success -> {
                    debug("quoted post arrived")
                    mutableState.update { it.copy(quoteOf = outcome.value, isLoadingQuote = false) }
                }

                is Outcome.Failure -> {
                    debug("quoted post failed: ${outcome.error::class.simpleName.orEmpty()}")
                    mutableState.update { it.copy(isLoadingQuote = false) }
                    queue(ComposeEvent.ShowError(outcome.error))
                }
            }
        }

        /** The post [postId], as the focus of its thread; without a session the account counts as signed out. */
        internal suspend fun fetchPost(postId: String): Outcome<Post> =
            when (val outcome = sessionLookup.await()?.run { timelines.thread(postId) }) {
                null -> Outcome.Failure(SessionError.Unauthorized)
                is Outcome.Success -> Outcome.Success(outcome.value.focus)
                is Outcome.Failure -> outcome
            }

        /** Publishes [draft]; without a session the account counts as signed out. */
        private suspend fun publish(draft: ComposeUiState): Outcome<Post> =
            sessionLookup.await()?.run {
                publishing.publish(draft.toPostDraft(replyToId = start.replyToId, idempotencyKey = idempotencyKey))
            } ?: Outcome.Failure(SessionError.Unauthorized)

        /** Queues [event] for the screen. */
        internal fun queue(event: ComposeEvent) {
            eventChannel.trySend(event)
        }

        /** Writes [message] to the log at the debug level. */
        internal fun debug(message: String) {
            log.log(LogLevel.Debug, LOG_TAG, message)
        }
    }

/**
 * Writes the text and warning of [filled] into the fields that are still empty, then has the state mirror
 * the fields again: a restored text or warning must not be replaced in the state alone.
 */
internal fun ComposeViewModel.prefillFields(filled: ComposeUiState) {
    if (textField.text.isEmpty()) {
        prefilled = filled.text
        textField.setTextAndPlaceCursorAtEnd(filled.text)
    }
    if (spoilerField.text.isEmpty()) spoilerField.setTextAndPlaceCursorAtEnd(filled.spoilerText)
    mutableState.update { it.copy(text = textField.text.toString(), spoilerText = spoilerField.text.toString()) }
}

/** Drops [handle] from the reply's recipients, or adds it back. */
public fun ComposeViewModel.toggleRecipient(handle: Handle) {
    mutableState.update { it.togglingRecipient(handle) }
    val state = mutableState.value
    debug("recipients changed: ${state.addressed.size} of ${state.replyRecipients.size}")
}
